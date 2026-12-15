package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.TimeoutException;

import java.time.Duration;

public final class MainPage extends BaseMobilePage {
    private static final By NAV = id("main_nav_bar");
    private static final By SEARCH_CARD = id("search_card");
    private static final By SETTINGS = id("main_drawer_settings_container");
    private static final By SYNC_DISMISS = clickableText(within("fragment_container"), "Not now");
    private static final By ALL_ARTICLES = clickableText(within("fragment_container"), "All articles");

    public MainPage(AndroidDriver driver) {
        super(driver);
    }

    public void returnToMain() {
        // An article or a dialog may be restored from the previous session.
        for (int attempt = 0; attempt < 6; attempt++) {
            try {
                new WebDriverWait(driver, Duration.ofSeconds(3)).until(d -> displayed(NAV));
                return;
            } catch (TimeoutException e) {
                driver.navigate().back();
            }
        }
        visible(NAV);
    }

    private void selectTab(String name) {
        visible(NAV);
        By selected = By.xpath(within("main_nav_bar") + "//*[@selected='true'][.//*[@text=" + literal(name) + "]]");
        if (!displayed(selected)) click(clickableText(within("main_nav_bar"), name));
    }

    public SearchPage openSearch() {
        selectTab("Search");
        click(SEARCH_CARD);
        return new SearchPage(driver);
    }

    public ArticlePage openHistoryArticle(String title) {
        selectTab("Search");
        visible(id("history_title"));
        click(clickableText(within("history_list"), title));
        return new ArticlePage(driver);
    }

    public void openSaved() {
        selectTab("Saved");
        visible(id("menu_filter_reading_lists_articles"));
        if (displayed(SYNC_DISMISS)) click(SYNC_DISMISS);
        click(ALL_ARTICLES);
        if (displayed(SYNC_DISMISS)) click(SYNC_DISMISS);
    }

    public boolean hasSavedArticle(String title) {
        return visible(By.xpath(within("fragment_container") + "//*[@text=" + literal(title) + "]")).isDisplayed();
    }

    public SettingsPage openSettings() {
        selectTab("More");
        click(SETTINGS);
        return new SettingsPage(driver);
    }
}
