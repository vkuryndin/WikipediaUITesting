package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.config.TestConfig;

import java.time.Duration;

public abstract class BaseMobilePage {
    protected final AndroidDriver driver;
    protected final WebDriverWait wait;
    protected static final String PREFIX = TestConfig.get("mobile.app.package") + ":id/";

    protected BaseMobilePage(AndroidDriver driver) {
        this.driver = driver;
        wait = new WebDriverWait(driver, Duration.ofSeconds(TestConfig.getPositiveInt("mobile.timeout.seconds")));
        wait.ignoring(StaleElementReferenceException.class);
    }

    protected static By id(String name) {
        return AppiumBy.id(PREFIX + name);
    }

    protected static String literal(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }
        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }
        throw new IllegalArgumentException("Unsupported XPath literal: " + value);
    }

    protected static String within(String resourceId) {
        return "//*[@resource-id=" + literal(PREFIX + resourceId) + "]";
    }

    protected static By text(String value) {
        return By.xpath("//*[@text=" + literal(value) + "]");
    }

    protected static By clickableText(String scope, String value) {
        return By.xpath("(" + scope + "//*[@text=" + literal(value)
                + "]/ancestor-or-self::*[@clickable='true'][1])[1]");
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void click(By locator) {
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }

    protected void invisible(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    protected boolean displayed(By locator) {
        try {
            return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    protected void enter(By locator, String value) {
        WebElement input = visible(locator);
        input.click();
        input.clear();
        input.sendKeys(value);
    }

    protected boolean awaitVisible(By locator) {
        return wait.until(d -> d.findElement(locator).isDisplayed());
    }

    protected void hideKeyboard() {
        if (driver.isKeyboardShown()) {
            driver.hideKeyboard();
        }
    }
}
