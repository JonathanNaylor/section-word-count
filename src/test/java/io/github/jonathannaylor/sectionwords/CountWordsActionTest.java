package io.github.jonathannaylor.sectionwords;

import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import java.util.stream.Collectors;

/** Runs inside a headless IDE. */
public class CountWordsActionTest extends BasePlatformTestCase {
  private static final String ID = "io.github.jonathannaylor.sectionwords.CountWords";
  private static final String TEXT = "# Intro\none two\n\n## Aim\nthree\n\n# End\nfour\n";

  private AnAction action() {
    AnAction action = ActionManager.getInstance().getAction(ID);
    assertNotNull("action is not registered in plugin.xml", action);
    return action;
  }

  public void testShownForMarkdownAndLatexOnly() {
    myFixture.configureByText("essay.md", TEXT);
    assertTrue(myFixture.testAction(action()).isEnabledAndVisible());
    myFixture.configureByText("essay.tex", "\\section{A}\nb");
    assertTrue(myFixture.testAction(action()).isEnabledAndVisible());
    myFixture.configureByText("notes.txt", TEXT);
    assertFalse(myFixture.testAction(action()).isEnabledAndVisible());
  }

  public void testRows() {
    assertEquals("Intro: 3 (2 without subsections)|    Aim: 1|End: 1",
        CountWordsAction.rows(TEXT, false).stream()
            .map(CountWordsAction.Row::label).collect(Collectors.joining("|")));
    assertEquals("Words by Section: 4 in Total", CountWordsAction.title(TEXT, false));
  }

  public void testJump() {
    myFixture.configureByText("essay.md", TEXT);
    CountWordsAction.jump(myFixture.getEditor(), CountWordsAction.rows(TEXT, false).get(2).offset());
    assertEquals(TEXT.indexOf("# End"), myFixture.getCaretOffset());
  }
}
