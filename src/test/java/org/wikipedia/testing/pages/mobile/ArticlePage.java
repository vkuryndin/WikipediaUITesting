package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import java.util.regex.Pattern;

public final class ArticlePage extends BaseMobilePage {
    private static final By CONTENTS = id("page_contents");
    private static final By TOC = id("toc_list");
    private static final By LANGUAGE = id("page_language");
    private static final By FIND = id("page_find_in_article");
    private static final By FIND_INPUT = By.xpath(within("find_in_page_input") + "//*[@resource-id='org.wikipedia:id/search_src_text']");
    private static final By NEXT = id("find_in_page_next");
    private static final By MATCH = id("find_in_page_match");
    private static final By SAVE = id("page_save");
    private static final By SHEET = id("design_bottom_sheet");
    private static final By SAVED_ICON = By.xpath(within("design_bottom_sheet") + "//*[@content-desc='Saved']");
    private static final By SAVED_BUTTON = By.xpath(within("design_bottom_sheet") + "//*[@content-desc='Saved']/ancestor::*[@clickable='true'][1]");
    private static final By OVERFLOW = id("page_toolbar_button_show_overflow_menu");
    private static final Pattern MATCH_COUNT = Pattern.compile("[1-9]\\d*\\s*/\\s*[1-9]\\d*");

    public ArticlePage(AndroidDriver driver) {
        super(driver);
    }

    private By heading(String title) {
        // Native accessibility tree exposes the loaded HTML heading in a WebView.
        return By.xpath("//android.webkit.WebView//android.widget.TextView[@heading='true' and @text=" + literal(title) + "]");
    }

    public String getHeading(String title) {
        return visible(heading(title)).getText();
    }

    public void navigateToSection(String section) {
        click(CONTENTS);
        visible(TOC);
        click(clickableText(within("toc_list"), section));
        invisible(TOC);
    }

    public boolean isSectionDisplayed(String section) {
        return visible(heading(section)).isDisplayed();
    }

    public LanguagePage openLanguages() {
        click(LANGUAGE);
        return new LanguagePage(driver);
    }

    public String findText(String query) {
        click(FIND);
        enter(FIND_INPUT, query);
        wait.until(d -> d.findElements(NEXT).stream().anyMatch(e -> e.isDisplayed() && e.isEnabled()));
        return wait.until(d -> {
            String value = d.findElements(MATCH).stream().filter(WebElement::isDisplayed)
                    .map(WebElement::getText).findFirst().orElse("");
            return MATCH_COUNT.matcher(value).matches() ? value : null;
        });
    }

    public String nextMatch(String previous) {
        click(NEXT);
        return wait.until(d -> {
            String current = d.findElements(MATCH).stream().filter(WebElement::isDisplayed)
                    .map(WebElement::getText).findFirst().orElse("");
            return MATCH_COUNT.matcher(current).matches() && !current.equals(previous) ? current : null;
        });
    }

    public void openSaveSheet() {
        click(SAVE);
        visible(SHEET);
        visible(SAVED_ICON);
    }

    public void closeSaveSheet() {
        driver.navigate().back();
        invisible(SHEET);
    }

    public void removeFromDefaultSavedList() {
        // The save sheet initially saves the article. Toggle its bookmark to undo.
        openSaveSheet();
        click(SAVED_BUTTON);
        invisible(SHEET);
    }

    public MainPage goHome() {
        click(OVERFLOW);
        click(id("page_home"));
        MainPage main = new MainPage(driver);
        main.returnToMain();
        return main;
    }
}
