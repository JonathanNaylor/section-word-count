package io.github.jonathannaylor.sectionwords;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Counts words under each heading of a Markdown or LaTeX document. */
final class SectionCounter {

  /** One heading. {@code own} counts the text up to the next heading; {@code total} adds subsections. */
  record Section(String title, int level, int offset, int own, int total) {}

  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+(?:['’\\-][\\p{L}\\p{N}]+)*");
  private static final Pattern MD_HEADING = Pattern.compile("^ {0,3}(#{1,6})[ \\t]+(.*?)(?:[ \\t]+#+)?[ \\t]*$");
  private static final Pattern MD_FENCE = Pattern.compile("^ {0,3}(`{3,}|~{3,}).*$");
  private static final Pattern TEX_HEADING =
      Pattern.compile("^\\s*\\\\(chapter|section|subsection|subsubsection)\\*?(?:\\[[^\\]]*])?\\{(.*)}.*$");
  private static final List<String> TEX_LEVELS =
      List.of("chapter", "section", "subsection", "subsubsection");

  private SectionCounter() {}

  static List<Section> count(String text, boolean latex) {
    List<String> titles = new ArrayList<>();
    List<int[]> data = new ArrayList<>(); // level, offset, words
    titles.add("");
    data.add(new int[] {0, 0, 0});
    String fence = null;
    boolean frontMatter = false;
    boolean comment = false;
    int offset = 0;
    int number = 0;
    for (String line : text.split("\n", -1)) {
      int start = offset;
      offset += line.length() + 1;
      number++;
      if (line.endsWith("\r")) {
        line = line.substring(0, line.length() - 1);
      }
      if (latex) {
        Matcher heading = TEX_HEADING.matcher(line);
        if (heading.matches()) {
          titles.add(plainLatex(heading.group(2)).replaceAll("[{}]", "").replaceAll("\\s+", " ").trim());
          data.add(new int[] {TEX_LEVELS.indexOf(heading.group(1)) + 1, start, 0});
        } else {
          data.get(data.size() - 1)[2] += words(plainLatex(line));
        }
        continue;
      }
      if (number == 1 && line.trim().equals("---")) {
        frontMatter = true;
        continue;
      }
      if (frontMatter) {
        frontMatter = !(line.trim().equals("---") || line.trim().equals("..."));
        continue;
      }
      Matcher mark = MD_FENCE.matcher(line);
      if (fence != null) {
        if (mark.matches() && mark.group(1).startsWith(fence) && line.trim().equals(mark.group(1))) {
          fence = null;
        }
        continue;
      }
      StringBuilder visible = new StringBuilder();
      int at = 0;
      while (at < line.length()) {
        int next = line.indexOf(comment ? "-->" : "<!--", at);
        if (!comment) {
          visible.append(line, at, next < 0 ? line.length() : next).append(' ');
        }
        if (next < 0) {
          break;
        }
        at = next + (comment ? 3 : 4);
        comment = !comment;
      }
      String shown = visible.toString();
      if (mark.matches() && !shown.isBlank()) {
        fence = mark.group(1);
        continue;
      }
      Matcher heading = MD_HEADING.matcher(shown);
      if (heading.matches()) {
        titles.add(plainMarkdown(heading.group(2)).trim());
        data.add(new int[] {heading.group(1).length(), start, 0});
      } else {
        data.get(data.size() - 1)[2] += words(plainMarkdown(shown));
      }
    }
    List<Section> result = new ArrayList<>();
    for (int i = 0; i < data.size(); i++) {
      int[] d = data.get(i);
      if (i == 0 && d[2] == 0) {
        continue; // nothing before the first heading
      }
      int total = d[2];
      for (int j = i + 1; i > 0 && j < data.size() && data.get(j)[0] > d[0]; j++) {
        total += data.get(j)[2];
      }
      result.add(new Section(titles.get(i), d[0], d[1], d[2], total));
    }
    return result;
  }

  static int words(String text) {
    int n = 0;
    Matcher m = WORD.matcher(text);
    while (m.find()) {
      n++;
    }
    return n;
  }

  /** Keeps link text and drops addresses, images and tags. */
  private static String plainMarkdown(String line) {
    return line.replaceAll("!\\[[^\\]]*]\\([^)]*\\)", " ")
        .replaceAll("\\[([^\\]]*)]\\([^)]*\\)", "$1")
        .replaceAll("<?https?://[^\\s>]+>?", " ")
        .replaceAll("</?[A-Za-z][^>]*>", " ");
  }

  /** Drops comments, references and command names, and keeps the text inside braces. */
  private static String plainLatex(String line) {
    return line.replaceAll("(?<!\\\\)%.*$", "")
        .replaceAll("\\\\(?:cite\\w*|ref|eqref|label|includegraphics|input|include|begin|end|usepackage|documentclass|bibliography\\w*)\\*?(?:\\[[^\\]]*])*\\{[^}]*}", " ")
        .replaceAll("\\$[^$]*\\$", " ")
        .replaceAll("\\\\[A-Za-z]+\\*?", " ")
        .replaceAll("\\\\([&%$#_])", "$1");
  }
}
