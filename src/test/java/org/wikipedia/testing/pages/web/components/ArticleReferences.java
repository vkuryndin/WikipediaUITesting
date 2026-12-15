package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.pages.web.BaseWebPage;

public final class ArticleReferences extends BaseWebPage {

    private static final By REFERENCE_DRAWER = By.cssSelector(".references-drawer.visible");
    private static final By DRAWER_CONTENT =
            By.cssSelector(".references-drawer.visible .main-reference-content");

    public ArticleReferences(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public String navigateTo(String referencePrefix) {
        WebElement link = waitClickable(By.cssSelector("a.mw-selflink-fragment[href^='#" + referencePrefix + "']"));
        String href = java.util.Objects.requireNonNull(link.getDomAttribute("href"), "Citation href is missing");
        String referenceId = href.substring(1);
        link.click();
        if (isMinerva()) {
            waitVisible(REFERENCE_DRAWER);
        } else {
            waitForUrlContaining("#" + referenceId);
        }
        return referenceId;
    }

    public String getReferenceText(String referenceId) {
        return getText(isMinerva() ? DRAWER_CONTENT : By.id(referenceId));
    }
}
