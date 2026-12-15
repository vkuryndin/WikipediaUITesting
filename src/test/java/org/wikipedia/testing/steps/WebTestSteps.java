package org.wikipedia.testing.steps;

import io.qameta.allure.Allure;
import org.openqa.selenium.WebDriver;
import org.wikipedia.testing.config.TestConfig;
import org.wikipedia.testing.pages.web.ArticlePage;
import org.wikipedia.testing.pages.web.HomePage;

import static org.testng.Assert.assertEquals;

public final class WebTestSteps {

    private final WebDriver driver;

    public WebTestSteps(WebDriver driver) {
        this.driver = driver;
    }

    public HomePage openHomePage() {
        return Allure.step("Open Wikipedia home page", () -> {
            HomePage homePage = new HomePage(driver);
            homePage.open();
            return homePage;
        });
    }

    public ArticlePage openArticleByPath(String path) {
        return Allure.step("Open article by URL: " + path, () -> {
            driver.get(TestConfig.getHttpOrigin("web.article.base.url") + path);
            return new ArticlePage(driver);
        });
    }

    public ArticlePage openArticleByPath(String path, String expectedTitle) {
        ArticlePage article = openArticleByPath(path);
        Allure.step("Verify source article: " + expectedTitle,
                () -> assertEquals(article.getHeading(), expectedTitle, "Unexpected source article heading"));
        return article;
    }

    public ArticlePage openArticle(String query) {
        return Allure.step("Open article: " + query, () -> {
            HomePage homePage = openHomePage();
            homePage.search(query);
            return new ArticlePage(driver);
        });
    }
}
