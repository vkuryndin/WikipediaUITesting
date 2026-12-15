package org.wikipedia.testing.pages.web;

import io.qameta.allure.Allure;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.wikipedia.testing.config.TestConfig;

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
    }

    public boolean isSearchInputDisplayed() {
        return awaitVisible(SEARCH_INPUT);
    }

    public boolean isSearchButtonDisplayed() {
        return awaitVisible(SEARCH_BUTTON);
    }

    public boolean isLanguageSelectorDisplayed() {
        return awaitVisible(LANGUAGE_SELECTOR);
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

    public boolean enterSearchQueryAndWaitForSuggestions(String query) {
        enterSearchQuery(query);
        try {
            return awaitVisible(SUGGESTIONS_DROPDOWN);
        } catch (TimeoutException e) {
            if (isWikimediaRateLimitPage(driver)) {
                throw e;
            }
            Allure.attachment("Search suggestions: first attempt timed out", e.getMessage());
            return Allure.step("Retry search suggestions after page refresh: " + query, () -> {
                driver.navigate().refresh();
                enterSearchQuery(query);
                return awaitVisible(SUGGESTIONS_DROPDOWN);
            });
        }
    }

    private static By suggestion(String articleTitle) {
        return By.xpath("//div[@class='suggestions-dropdown']"
                + "//a[contains(@class,'suggestion-link')]"
                + "[.//h3[normalize-space(.)=" + xpathLiteral(articleTitle) + "]]");
    }

    private static String xpathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        return "concat('" + String.join("', \"'\", '", value.split("'", -1)) + "')";
    }

    public boolean hasSuggestion(String articleTitle) {
        return awaitVisible(suggestion(articleTitle));
    }

    public void selectSuggestion(String articleTitle) {
        click(suggestion(articleTitle));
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
