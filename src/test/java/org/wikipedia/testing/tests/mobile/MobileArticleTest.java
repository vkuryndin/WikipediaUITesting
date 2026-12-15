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
        assertNotEquals(next, first, "Search did not advance to another match");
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
    }
}
