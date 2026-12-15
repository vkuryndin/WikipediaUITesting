package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.pages.web.BaseWebPage;

public final class ArticleSections extends BaseWebPage {

    public ArticleSections(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public void navigateTo(String sectionId) {
        // В мобильной теме Minerva разделы раскрываются отдельными кнопками.
        if (isMinerva()) {
            expandMobileSection(sectionId);
            return;
        }

        clickFirstVisible(By.cssSelector("a.vector-toc-link[href='#" + sectionId + "']"));
        waitForUrlContaining("#" + sectionId);
    }

    private void expandMobileSection(String sectionId) {
        By toggle = By.cssSelector(
                "button[aria-controls='" + sectionId + "-collapsible-content']"
        );
        WebElement button = waitClickable(toggle);
        if ("false".equals(button.getDomAttribute("aria-expanded"))) {
            button.click();
        }
        wait.until(ExpectedConditions.attributeToBe(toggle, "aria-expanded", "true"));
        waitVisible(By.id(sectionId + "-collapsible-content"));
    }

    public String getHeading(String sectionId) {
        return getText(By.id(sectionId));
    }
}
