package io.github.jonathannaylor.sectionwords;

import static org.junit.Assert.assertEquals;

import java.util.stream.Collectors;
import org.junit.Test;

public class SectionCounterTest {
  private static String run(String text, boolean latex) {
    return SectionCounter.count(text, latex).stream()
        .map(s -> s.level() + ":" + s.title() + ":" + s.own() + ":" + s.total())
        .collect(Collectors.joining("|"));
  }

  @Test public void nestedSections() {
    assertEquals("1:Intro:2:7|2:Aim:3:5|3:Detail:2:2|1:End:1:1",
        run("# Intro\none two\n## Aim\na b c\n### Detail ###\nd e\n# End\nx", false));
  }

  @Test public void textBeforeFirstHeading() {
    assertEquals("0::2:2|1:A:1:1", run("hello there\n# A\nb", false));
  }

  @Test public void skipsCodeFrontMatterAndComments() {
    assertEquals("1:A:3:3",
        run("---\ntitle: x y z\n---\n# A\none\n```sh\n# not a heading\nls\n```\ntwo <!-- not\ncounted --> three", false));
  }

  @Test public void linksAndApostrophes() {
    assertEquals("1:A:5:5", run("# A\nIt's a [well-known guide](https://example.org/a/b) ![img](x.png) https://x.org ok", false));
  }

  @Test public void windowsLines() {
    assertEquals("1:A:2:3|2:B:1:1", run("# A\r\none two\r\n## B\r\nthree", false));
    assertEquals(14, SectionCounter.count("# A\r\none two\r\n## B\r\nthree", false).get(1).offset());
  }

  @Test public void latex() {
    assertEquals("2:Method:4:7|3:Data & new tools:3:3",
        run("\\section{Method}\nWe asked \\textbf{sixty} people \\cite{naylor2026}. % note\n\\subsection*{Data \\& \\emph{new} tools}\nThree new words $x+y$", true));
  }

  @Test public void empty() {
    assertEquals("", run("", false));
  }
}
