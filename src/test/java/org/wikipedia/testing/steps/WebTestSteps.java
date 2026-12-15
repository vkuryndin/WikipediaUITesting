package org.wikipedia.testing.steps;

import org.openqa.selenium.WebDriver;
import org.wikipedia.testing.pages.web.ArticlePage;
import org.wikipedia.testing.pages.web.HomePage;

public final class WebTestSteps {

    private final WebDriver driver;

    public WebTestSteps(WebDriver driver) {
        this.driver = driver;
    }

    public HomePage openHomePage() {
        HomePage homePage = new HomePage(driver);
        homePage.open();
        return homePage;
    }

    public ArticlePage openArticle(String query) {
        HomePage homePage = openHomePage();
        homePage.search(query);
        return new ArticlePage(driver);
    }
}
