package org.wikipedia.testing.tests.mobile;

import org.testng.annotations.Test;
import org.wikipedia.testing.pages.mobile.ArticlePage;

import static org.testng.Assert.*;
import static org.wikipedia.testing.data.MobileTestData.*;

public final class MobileArticleTest extends BaseMobileTest {
    @Test(description = "Navigate to an article section via contents", groups = {"regression"})
    public void shouldNavigateToSection() {
        ArticlePage article = steps.openArticle(JAVA_QUERY, JAVA_TITLE);
        article.navigateToSection(SECTION);
        assertTrue(article.isSectionDisplayed(SECTION), "Target section heading is not visible");
    }

    @Test(description = "Open the Russian version of an article", groups = {"regression"})
    public void shouldSwitchArticleLanguage() {
        ArticlePage article = steps.openArticle(JAVA_QUERY, JAVA_TITLE);
        ArticlePage translated = article.openLanguages().selectLanguage(RUSSIAN);
        assertEquals(translated.getHeading(RUSSIAN_TITLE), RUSSIAN_TITLE, "Unexpected Russian article heading");
    }

    @Test(description = "Find text within an article and navigate matches", groups = {"regression"})
    public void shouldFindTextInArticle() {
        ArticlePage article = steps.openArticle(JAVA_QUERY, JAVA_TITLE);
        String first = article.findText(FIND_QUERY);
        String next = article.nextMatch(first);
        int[] initial = matchNumbers(first);
        int[] following = matchNumbers(next);
        assertTrue(initial[1] > 1, "Expected more than one match");
        assertTrue(initial[0] >= 1 && initial[0] <= initial[1], "Invalid initial match index");
        assertEquals(following[1], initial[1], "Match count changed");
        assertEquals(following[0], initial[0] % initial[1] + 1, "Search did not advance to the next match");
    }

    @Test(description = "Save an article and verify it in Saved", groups = {"regression"})
    public void shouldSaveArticle() {
        ArticlePage article = steps.openArticle(SAVE_TITLE, SAVE_TITLE);
        // Normalize only the dedicated test article, never clear the user's lists.
        article.removeFromDefaultSavedList();
        article.openSaveSheet();
        article.closeSaveSheet();
        var main = article.goHome();
        main.openSaved();
        assertTrue(main.hasSavedArticle(SAVE_TITLE), "Article is missing from Saved");
        // Restore the dedicated test article's unsaved state after the assertion.
        ArticlePage saved = main.openSavedArticle(SAVE_TITLE);
        saved.getHeading(SAVE_TITLE);
        saved.removeFromDefaultSavedList();
    }

    private static int[] matchNumbers(String value) {
        String[] parts = value.split("\\s*/\\s*");
        return new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
    }
}
