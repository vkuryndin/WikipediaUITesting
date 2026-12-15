package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.wikipedia.testing.config.TestConfig;

import java.util.List;

public class HomePage extends BaseWebPage {

    private static final By SEARCH_INPUT = By.id("searchInput");
    private static final By SEARCH_BUTTON = By.cssSelector("button[type='submit']");
    private static final By LANGUAGE_SELECTOR = By.id("js-lang-list-button");
    private static final By SUGGESTIONS_DROPDOWN = By.className("suggestions-dropdown");
    private static final By SUGGESTION_TITLES =
            By.cssSelector(".suggestions-dropdown .suggestion-title");

    public HomePage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        driver.get(TestConfig.getHttpUrl("web.base.url"));
        waitVisible(SEARCH_INPUT);
    }

    public boolean isSearchInputDisplayed() {
        return waitVisible(SEARCH_INPUT).isDisplayed();
    }

    public boolean isSearchButtonDisplayed() {
        return waitVisible(SEARCH_BUTTON).isDisplayed();
    }

    public boolean isLanguageSelectorDisplayed() {
        return waitVisible(LANGUAGE_SELECTOR).isDisplayed();
    }

    public void search(String query) {
        enterSearchQuery(query);
        click(SEARCH_BUTTON);
    }

    public void enterSearchQuery(String query) {
        WebElement input = waitClickable(SEARCH_INPUT);
        input.clear();
        input.sendKeys(query);
    }

    public boolean isSuggestionsDropdownDisplayed() {
        return waitVisible(SUGGESTIONS_DROPDOWN).isDisplayed();
    }

    public List<String> getSuggestionTitles() {
        return waitAllVisible(SUGGESTION_TITLES).stream()
                .map(WebElement::getText)
                .toList();
    }

    public void selectSuggestion(String articleTitle) {
        By suggestion = By.xpath(
                "//div[@class='suggestions-dropdown']"
                        + "//a[contains(@class,'suggestion-link')]"
                        + "[.//h3[normalize-space(.)='" + articleTitle + "']]"
        );
        click(suggestion);
    }

    public void searchUsingEnter(String query) {
        enterSearchQuery(query);
        waitClickable(SEARCH_INPUT).sendKeys(Keys.ENTER);
    }

    public void clearSearchQuery() {
        WebElement input = waitClickable(SEARCH_INPUT);
        input.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        input.sendKeys(Keys.BACK_SPACE);
    }

    public String getSearchQuery() {
        return waitVisible(SEARCH_INPUT).getDomProperty("value");
    }

    public boolean areSuggestionsHidden() {
        return wait.until(d -> d.findElements(SUGGESTION_TITLES).stream()
                .noneMatch(WebElement::isDisplayed));
    }
}
