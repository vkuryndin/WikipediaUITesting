package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.wikipedia.testing.config.TestConfig;


public class HomePage extends BaseWebPage {

    private static final By SEARCH_INPUT = By.id("searchInput");
    private static final By SEARCH_BUTTON = By.cssSelector("button[type='submit']");
    private static final By DONATION_BANNER = By.cssSelector("body.overlay-banner-open .overlay-banner-main");
    private static final By DONATION_MINIMIZE = By.cssSelector(".overlay-banner-main button[aria-label='minimize']");
    private static final By DONATION_CLOSE = By.cssSelector(".overlay-banner-close[aria-label='close']");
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
        clickSearchControl(SEARCH_BUTTON);
    }

    private void clickSearchControl(By locator) {
        try {
            click(locator);
        } catch (ElementClickInterceptedException error) {
            if (driver.findElements(DONATION_MINIMIZE).stream().anyMatch(WebElement::isDisplayed)) {
                click(DONATION_MINIMIZE);
                waitInvisible(DONATION_BANNER);
                try {
                    click(locator);
                    return;
                } catch (ElementClickInterceptedException stillBlocked) {
                    if (!driver.findElements(DONATION_CLOSE).stream().anyMatch(WebElement::isDisplayed)) {
                        throw stillBlocked;
                    }
                }
            } else if (!driver.findElements(DONATION_CLOSE).stream().anyMatch(WebElement::isDisplayed)) {
                throw error;
            }
            if (driver.findElements(DONATION_CLOSE).stream().anyMatch(WebElement::isDisplayed)) {
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", waitClickable(DONATION_CLOSE));
                waitInvisible(DONATION_CLOSE);
            }
            click(locator);
        }
    }

    public void enterSearchQuery(String query) {
        WebElement input = waitClickable(SEARCH_INPUT);
        input.clear();
        input.sendKeys(query);
    }

    public boolean isSuggestionsDropdownDisplayed() {
        return awaitVisible(SUGGESTIONS_DROPDOWN);
    }

    private static By suggestion(String articleTitle) {
        return By.xpath("//div[@class='suggestions-dropdown']"
                + "//a[contains(@class,'suggestion-link')]"
                + "[.//h3[normalize-space(.)='" + articleTitle + "']]");
    }

    public boolean hasSuggestion(String articleTitle) {
        return awaitVisible(suggestion(articleTitle));
    }

    public void selectSuggestion(String articleTitle) {
        clickSearchControl(suggestion(articleTitle));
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
