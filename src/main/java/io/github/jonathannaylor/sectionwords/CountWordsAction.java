package io.github.jonathannaylor.sectionwords;

import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.ScrollType;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.vfs.VirtualFile;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Lists the headings of the open document with their word counts and jumps to the chosen one. */
public final class CountWordsAction extends AnAction {

  /** One line of the list. */
  record Row(String label, int offset) {
    @Override
    public String toString() {
      return label;
    }
  }

  @Override
  public @NotNull ActionUpdateThread getActionUpdateThread() {
    return ActionUpdateThread.BGT;
  }

  @Override
  public void update(@NotNull AnActionEvent e) {
    e.getPresentation().setEnabledAndVisible(
        e.getData(CommonDataKeys.EDITOR) != null
            && isSupported(e.getData(CommonDataKeys.VIRTUAL_FILE)));
  }

  @Override
  public void actionPerformed(@NotNull AnActionEvent e) {
    Editor editor = e.getData(CommonDataKeys.EDITOR);
    VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
    if (editor == null || file == null) {
      return;
    }
    String text = editor.getDocument().getText();
    boolean latex = isLatex(file);
    JBPopupFactory.getInstance()
        .createPopupChooserBuilder(rows(text, latex))
        .setTitle(title(text, latex))
        .setItemChosenCallback(row -> jump(editor, row.offset()))
        .setNamerForFiltering(Row::label)
        .createPopup()
        .showInBestPositionFor(editor);
  }

  static boolean isSupported(@Nullable VirtualFile file) {
    if (file == null) {
      return false;
    }
    String extension = extension(file);
    return extension.equals("md") || extension.equals("markdown") || isLatex(file);
  }

  static boolean isLatex(@NotNull VirtualFile file) {
    return extension(file).equals("tex");
  }

  private static String extension(VirtualFile file) {
    String extension = file.getExtension();
    return extension == null ? "" : extension.toLowerCase(Locale.ROOT);
  }

  static String title(String text, boolean latex) {
    int sum = SectionCounter.count(text, latex).stream().mapToInt(SectionCounter.Section::own).sum();
    return "Words by Section: " + String.format(Locale.ROOT, "%,d", sum) + " in Total";
  }

  static List<Row> rows(String text, boolean latex) {
    List<SectionCounter.Section> sections = SectionCounter.count(text, latex);
    int top = sections.stream().mapToInt(SectionCounter.Section::level).filter(l -> l > 0).min().orElse(1);
    List<Row> rows = new ArrayList<>();
    for (SectionCounter.Section s : sections) {
      String name = s.level() == 0 ? "(before the first heading)" : s.title().isEmpty() ? "(untitled)" : s.title();
      String count = String.format(Locale.ROOT, "%,d", s.total());
      if (s.own() != s.total()) {
        count += String.format(Locale.ROOT, " (%,d without subsections)", s.own());
      }
      rows.add(new Row("    ".repeat(Math.max(0, s.level() - top)) + name + ": " + count, s.offset()));
    }
    return rows;
  }

  static void jump(Editor editor, int offset) {
    if (editor.isDisposed()) {
      return;
    }
    editor.getCaretModel().moveToOffset(Math.min(offset, editor.getDocument().getTextLength()));
    editor.getScrollingModel().scrollToCaret(ScrollType.CENTER);
  }
}
