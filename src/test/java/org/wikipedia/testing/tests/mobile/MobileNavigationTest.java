package org.wikipedia.testing.tests.mobile;

import org.testng.annotations.Test;
import org.wikipedia.testing.pages.mobile.ArticlePage;
import org.wikipedia.testing.pages.mobile.SettingsPage;

import static org.testng.Assert.*;
import static org.wikipedia.testing.data.MobileTestData.*;

public final class MobileNavigationTest extends BaseMobileTest {
    @Test(description = "Reopen an article from reading history", groups = {"regression"})
    public void shouldOpenArticleFromHistory() {
        ArticlePage article = steps.openArticle(JAVA_QUERY, JAVA_TITLE);
        var main = article.goHome();
        assertEquals(main.openHistoryArticle(JAVA_TITLE).getHeading(JAVA_TITLE), JAVA_TITLE);
    }

    @Test(description = "Open application settings", groups = {"smoke", "regression"})
    public void shouldOpenSettings() {
        SettingsPage settings = steps.returnToMain().openSettings();
        assertEquals(settings.getTitle(), "Settings");
        assertTrue(settings.hasLanguageSetting(), "Wikipedia languages setting is absent");
    }
}
