package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public final class SearchPage extends BaseMobilePage {
    private static final By INPUT = id("search_src_text");
    private static final By CLEAR = id("search_close_btn");
    private static final By RECENT = id("search_panel_recent");
    private static final By NO_RESULTS = By.xpath(within("fragment_search_results") + "//*[@text='No results']");

    public SearchPage(AndroidDriver driver) {
        super(driver);
        visible(INPUT);
    }

    public void search(String query) {
        enter(INPUT, query);
        hideKeyboard();
    }

    private By result(String title) {
        return By.xpath(within("fragment_search_results") + "//*[@text=" + literal(title) + "]");
    }

    public boolean hasResult(String title) {
        return visible(result(title)).isDisplayed();
    }

    public boolean hasNoResults() {
        return visible(NO_RESULTS).isDisplayed();
    }

    public ArticlePage openResult(String title) {
        click(clickableText(within("fragment_search_results"), title));
        return new ArticlePage(driver);
    }

    public void clear() {
        click(CLEAR);
        invisible(CLEAR);
        visible(RECENT);
    }

    public boolean isCleared(String oldTitle) {
        invisible(result(oldTitle));
        return wait.until(ExpectedConditions.invisibilityOfElementLocated(CLEAR))
                && visible(RECENT).isDisplayed();
    }
}
