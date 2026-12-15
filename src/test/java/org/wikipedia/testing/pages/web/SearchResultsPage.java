package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class SearchResultsPage extends BaseWebPage {

    private static final By SEARCH_RESULTS = By.className("searchresults");
    private static final By NO_RESULTS_MESSAGE = By.className("mw-search-nonefound");

    public SearchResultsPage(WebDriver driver) {
        super(driver);
    }

    public boolean isSearchResultsDisplayed() {
        return awaitVisible(SEARCH_RESULTS);
    }

    public String getNoResultsMessage() {
        return getText(NO_RESULTS_MESSAGE);
    }
}
