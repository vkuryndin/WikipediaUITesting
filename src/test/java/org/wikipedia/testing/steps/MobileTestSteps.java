package org.wikipedia.testing.steps;

import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Allure;
import org.wikipedia.testing.config.TestConfig;
import org.wikipedia.testing.pages.mobile.ArticlePage;
import org.wikipedia.testing.pages.mobile.MainPage;
import org.wikipedia.testing.pages.mobile.SearchPage;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.wikipedia.testing.data.WikipediaTestData.ARTICLE_URL_PREFIX;

public final class MobileTestSteps {
    private final AndroidDriver driver;
    private final MainPage main;

    public MobileTestSteps(AndroidDriver driver) {
        this.driver = driver;
        main = new MainPage(driver);
    }

    public MainPage returnToMain() {
        return Allure.step("Return to Wikipedia main screen", () -> {
            main.returnToMain();
            return main;
        });
    }

    public SearchPage search(String query) {
        return Allure.step("Search for: " + query, () -> {
            SearchPage search = returnToMain().openSearch();
            search.search(query);
            return search;
        });
    }

    public ArticlePage openArticle(String query, String title) {
        return Allure.step("Open article: " + title, () -> {
            ArticlePage article = search(query).openResult(title);
            article.getHeading(title);
            return article;
        });
    }

    public ArticlePage reopenArticleForCleanup(String title) {
        try {
            return openArticleByLink(title);
        } catch (RuntimeException firstError) {
            // При ошибке открытия статьи для очистки перезапускаем приложение и повторяем переход.
            try {
                String appPackage = TestConfig.get("mobile.app.package");
                driver.terminateApp(appPackage);
                driver.activateApp(appPackage);
                return openArticleByLink(title);
            } catch (RuntimeException recoveryError) {
                recoveryError.addSuppressed(firstError);
                throw recoveryError;
            }
        }
    }

    public ArticlePage openArticleByLink(String title) {
        return Allure.step("Open article by deep link: " + title, () -> {
            String url = ARTICLE_URL_PREFIX + URLEncoder.encode(title.replace(' ', '_'), StandardCharsets.UTF_8);
            driver.executeScript("mobile: deepLink", Map.of(
                    "url", url,
                    "package", TestConfig.get("mobile.app.package")));
            ArticlePage article = new ArticlePage(driver);
            article.getHeading(title);
            return article;
        });
    }
}
