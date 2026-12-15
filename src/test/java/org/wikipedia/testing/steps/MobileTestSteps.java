package org.wikipedia.testing.steps;

import io.appium.java_client.android.AndroidDriver;
import io.qameta.allure.Allure;
import org.wikipedia.testing.pages.mobile.ArticlePage;
import org.wikipedia.testing.pages.mobile.MainPage;
import org.wikipedia.testing.pages.mobile.SearchPage;

public final class MobileTestSteps {
    private final MainPage main;

    public MobileTestSteps(AndroidDriver driver) {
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
}
