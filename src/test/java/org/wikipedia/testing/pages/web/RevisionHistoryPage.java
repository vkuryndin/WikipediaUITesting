package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class RevisionHistoryPage extends BaseWebPage {

    private static final By REVISION_ENTRIES = By.cssSelector("ul.mw-contributions-list li");

    public RevisionHistoryPage(WebDriver driver) {
        super(driver);
    }

    RevisionHistoryPage(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public int getRevisionCount() {
        return waitAllVisible(REVISION_ENTRIES).size();
    }
}
