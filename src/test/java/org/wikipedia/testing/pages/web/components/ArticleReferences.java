package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.pages.web.BaseWebPage;

public final class ArticleReferences extends BaseWebPage {

    private static final By REFERENCE_DRAWER = By.cssSelector(".references-drawer.visible");
    private static final By DRAWER_CONTENT =
            By.cssSelector(".references-drawer.visible .main-reference-content");

    public ArticleReferences(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public void navigateTo(String referenceId) {
        click(By.cssSelector("a.mw-selflink-fragment[href='#" + referenceId + "']"));
        if (isMinerva()) {
            waitVisible(REFERENCE_DRAWER);
        } else {
            waitForUrlContaining("#" + referenceId);
        }
    }

    public String getReferenceText(String referenceId) {
        return getText(isMinerva() ? DRAWER_CONTENT : By.id(referenceId));
    }
}
