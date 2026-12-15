package org.wikipedia.testing.steps;

import io.appium.java_client.android.AndroidDriver;
import org.wikipedia.testing.pages.mobile.ArticlePage;
import org.wikipedia.testing.pages.mobile.MainPage;
import org.wikipedia.testing.pages.mobile.SearchPage;

public final class MobileTestSteps {
    private final MainPage main;

    public MobileTestSteps(AndroidDriver driver) {
        main = new MainPage(driver);
    }

    public MainPage main() {
        main.returnToMain();
        return main;
    }

    public SearchPage search(String query) {
        SearchPage search = main().openSearch();
        search.search(query);
        return search;
    }

    public ArticlePage openArticle(String query, String title) {
        ArticlePage article = search(query).openResult(title);
        article.getHeading(title);
        return article;
    }
}
