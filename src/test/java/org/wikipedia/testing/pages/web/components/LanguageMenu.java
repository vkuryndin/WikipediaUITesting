package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.pages.web.BaseWebPage;

public final class LanguageMenu extends BaseWebPage {

    private static final By DESKTOP_LANGUAGE_BUTTON = By.id("p-lang-btn-label");
    private static final By MOBILE_LANGUAGE_BUTTON = By.cssSelector("#language-selector a");

    public LanguageMenu(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public void open() {
        if (isMinerva()) {
            click(MOBILE_LANGUAGE_BUTTON);
        } else {
            WebElement button = waitVisible(DESKTOP_LANGUAGE_BUTTON);
            new Actions(driver).moveToElement(button).click().perform();
        }
    }

    public void select(String articleUrl) {
        clickFirstVisible(By.cssSelector("a[href='" + articleUrl + "']"));
        waitForUrl(articleUrl);
    }
}
