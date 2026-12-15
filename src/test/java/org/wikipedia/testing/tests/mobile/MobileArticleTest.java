package org.wikipedia.testing.tests.mobile;

import org.testng.annotations.Test;
import org.wikipedia.testing.pages.mobile.ArticlePage;
import org.wikipedia.testing.pages.mobile.MainPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.wikipedia.testing.data.MobileTestData.FIND_QUERY;
import static org.wikipedia.testing.data.MobileTestData.JAVA_TITLE;
import static org.wikipedia.testing.data.MobileTestData.RUSSIAN;
import static org.wikipedia.testing.data.MobileTestData.RUSSIAN_TITLE;
import static org.wikipedia.testing.data.MobileTestData.SAVE_TITLE;
import static org.wikipedia.testing.data.MobileTestData.SECTION;

public final class MobileArticleTest extends BaseMobileTest {
    @Test(description = "Navigate to an article section via contents", groups = {"regression"})
    public void shouldNavigateToSection() {
        ArticlePage article = steps.openArticleByLink(JAVA_TITLE);
        article.navigateToSection(SECTION);
        assertTrue(article.isSectionDisplayed(SECTION), "Target section heading is not visible");
    }

    @Test(description = "Open the Russian version of an article", groups = {"regression"})
    public void shouldSwitchArticleLanguage() {
        ArticlePage article = steps.openArticleByLink(JAVA_TITLE);
        ArticlePage translated = article.openLanguages().selectLanguage(RUSSIAN);
        assertEquals(translated.getHeading(RUSSIAN_TITLE), RUSSIAN_TITLE, "Unexpected Russian article heading");
        assertTrue(translated.hasRussianText(), "Russian article content is missing");
    }

    @Test(description = "Find text within an article and navigate matches", groups = {"regression"})
    public void shouldFindTextInArticle() {
        ArticlePage article = steps.openArticleByLink(JAVA_TITLE);
        String first = article.findText(FIND_QUERY);
        String next = article.nextMatch(first);
        MatchPosition initial = matchNumbers(first);
        MatchPosition following = matchNumbers(next);
        assertTrue(initial.total() > 1, "Expected more than one match");
        assertTrue(initial.index() >= 1 && initial.index() <= initial.total(), "Invalid initial match index");
        assertEquals(following.total(), initial.total(), "Match count changed");
        assertEquals(following.index(), initial.index() % initial.total() + 1, "Search did not advance to the next match");
    }

    @Test(description = "Save an article and verify it in Saved", groups = {"regression"})
    public void shouldSaveArticle() {
        ArticlePage article = steps.openArticleByLink(SAVE_TITLE);
        ArticlePage saved = null;
        Throwable failure = null;
        try {
            // Перед проверкой удаляем из Saved только тестовую статью, сохраняя остальные записи.
            article.removeFromDefaultSavedList();
            article.openSaveSheet();
            article.closeSaveSheet();
            MainPage main = article.goHome();
            main.openSaved();
            assertTrue(main.hasSavedArticle(SAVE_TITLE), "Article is missing from Saved");
            ArticlePage candidate = main.openSavedArticle(SAVE_TITLE);
            candidate.getHeading(SAVE_TITLE);
            saved = candidate;
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            // Удаляем тестовую статью после завершения сценария, включая случаи падения теста.
            try {
                ArticlePage cleanup = saved == null ? steps.reopenArticleForCleanup(SAVE_TITLE) : saved;
                cleanup.removeFromDefaultSavedList();
            } catch (RuntimeException | AssertionError cleanupError) {
                if (failure == null) {
                    throw cleanupError;
                }
                // Сохраняем первоначальную ошибку теста вместе с ошибкой очистки.
                failure.addSuppressed(cleanupError);
            }
        }
    }

    private static MatchPosition matchNumbers(String value) {
        String[] parts = value.split("\\s*/\\s*");
        return new MatchPosition(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
    }

    private record MatchPosition(int index, int total) { }
}
