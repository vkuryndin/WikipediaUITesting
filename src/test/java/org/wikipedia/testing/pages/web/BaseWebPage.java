package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.config.TestConfig;

import java.time.Duration;

public abstract class BaseWebPage {

    private static final By MINERVA_SKIN = By.cssSelector("body.skin-minerva");

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BaseWebPage(WebDriver driver) {
        this(driver, new WebDriverWait(driver,
                Duration.ofSeconds(TestConfig.getPositiveInt("web.timeout.seconds"))));
    }

    protected BaseWebPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    protected WebElement waitVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected boolean awaitVisible(By locator) {
        return wait.until(d -> {
            try {
                return d.findElement(locator).isDisplayed();
            } catch (StaleElementReferenceException e) {
                return false;
            }
        });
    }

    protected WebElement waitClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected WebElement waitPresent(By locator) {
        return wait.until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    protected void waitInvisible(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    protected void click(By locator) {
        waitClickable(locator).click();
    }

    protected void clickFirstVisible(By locator) {
        wait.until(d -> d.findElements(locator).stream()
                .filter(WebElement::isDisplayed)
                .filter(WebElement::isEnabled)
                .findFirst()
                .orElse(null)).click();
    }

    protected String getText(By locator) {
        return waitVisible(locator).getText();
    }

    protected void waitForUrl(String url) {
        wait.until(ExpectedConditions.urlToBe(url));
    }

    protected void waitForUrlContaining(String fragment) {
        wait.until(ExpectedConditions.urlContains(fragment));
    }

    protected boolean isMinerva() {
        return !driver.findElements(MINERVA_SKIN).isEmpty();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}
