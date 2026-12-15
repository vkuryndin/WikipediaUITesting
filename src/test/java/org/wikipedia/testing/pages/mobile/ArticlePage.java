package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.regex.Pattern;

public final class ArticlePage extends BaseMobilePage {
    private static final By CONTENTS = id("page_contents");
    private static final By TOC = id("toc_list");
    private static final By FIND_CONTAINER = id("find_in_page_container");
    private static final By LANGUAGE = id("page_language");
    private static final By FIND = id("page_find_in_article");
    private static final By FIND_INPUT = id("search_src_text");
    private static final By NEXT = id("find_in_page_next");
    private static final By MATCH = id("find_in_page_match");
    private static final By SAVE = id("page_save");
    private static final By SHEET = id("design_bottom_sheet");
    private static final By SAVED_ICON = By.xpath(within("design_bottom_sheet") + "//*[@content-desc='Saved']");
    private static final By SAVED_BUTTON = By.xpath(within("design_bottom_sheet") + "//*[@content-desc='Saved']/ancestor::*[@clickable='true'][1]");
    private static final By OVERFLOW = id("page_toolbar_button_show_overflow_menu");
    private static final By ARTICLE_TEXT = By.xpath("//android.webkit.WebView//*[@resource-id='pcs']//android.widget.TextView[@text]");
    private static final Pattern RUSSIAN_TEXT = Pattern.compile("\\p{IsCyrillic}{2,}\\s+\\p{IsCyrillic}{2,}");
    private static final By ARTICLE_HEADING = By.xpath("(//android.webkit.WebView//*[@resource-id='pcs']/android.view.View[1]/android.widget.TextView[1])[1]");
    private static final By DONATION_CLOSE = By.xpath(within("dialogContainer")
            + "[.//*[@resource-id=" + literal(PREFIX + "positiveButton") + " and @text='Donate now']]"
            + "//*[@resource-id=" + literal(PREFIX + "closeButton") + " and @content-desc='Close']");
    private static final Pattern MATCH_COUNT = Pattern.compile("[1-9]\\d*\\s*/\\s*[1-9]\\d*");

    public ArticlePage(AndroidDriver driver) {
        super(driver);
    }

    private static By heading(String title) {
        // Разные версии WebView обозначают заголовки через атрибут heading или идентификатор элемента.
        return By.xpath("//android.webkit.WebView//android.widget.TextView[@text=" + literal(title)
                + " and (@heading='true' or @resource-id=" + literal(title.replace(' ', '_')) + ")]");
    }

    public String getHeading(String expectedTitle) {
        // Получаем заголовок из содержимого статьи с учётом особенностей разметки WebView.
        // Ждём появления заголовка нужной статьи после перехода.
        return wait.until(d -> {
            for (WebElement close : d.findElements(DONATION_CLOSE)) {
                if (close.isDisplayed() && close.isEnabled()) {
                    close.click();
                    return null;
                }
            }
            WebElement heading = d.findElement(ARTICLE_HEADING);
            String actual = heading.getText();
            return expectedTitle.equals(actual) && heading.isDisplayed() ? actual : null;
        });
    }

    public String getDocumentTitle(String expectedTitle) {
        // При повторном открытии статьи WebView может предоставлять её название только на уровне документа.
        By document = By.xpath(within("page_contents_container")
                + "//android.webkit.WebView[@text=" + literal(expectedTitle) + "]");
        return visible(document).getText();
    }

    public boolean hasRussianText() {
        // Заголовок Java одинаков в обеих версиях статьи, поэтому дополнительно проверяем текст на кириллице.
        return wait.until(d -> d.findElements(ARTICLE_TEXT).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .anyMatch(value -> RUSSIAN_TEXT.matcher(value).find()));
    }

    public void navigateToSection(String section) {
        click(CONTENTS);
        click(clickableText(within("toc_list"), section));
        invisible(TOC);
    }

    public boolean isSectionDisplayed(String section) {
        return awaitVisible(heading(section));
    }

    public LanguagePage openLanguages() {
        click(LANGUAGE);
        return new LanguagePage(driver);
    }

    public String findText(String query) {
        click(FIND);
        enter(FIND_INPUT, query);
        return waitForMatch(null);
    }

    public String nextMatch(String previous) {
        click(NEXT);
        return waitForMatch(previous);
    }

    private String waitForMatch(String previous) {
        return wait.until(d -> {
            String current = d.findElements(MATCH).stream().filter(WebElement::isDisplayed)
                    .map(WebElement::getText).findFirst().orElse("");
            return MATCH_COUNT.matcher(current).matches() && !current.equals(previous) ? current : null;
        });
    }

    public void openSaveSheet() {
        click(SAVE);
        visible(SAVED_ICON);
    }

    public void closeSaveSheet() {
        driver.navigate().back();
        invisible(SHEET);
    }

    public void removeFromDefaultSavedList() {
        // При открытии панели статья сразу сохраняется. Повторное нажатие на закладку отменяет сохранение.
        openSaveSheet();
        click(SAVED_BUTTON);
        invisible(SHEET);
    }

    boolean canGoHome() {
        return displayed(OVERFLOW) && !displayed(TOC) && !displayed(FIND_CONTAINER);
    }

    public MainPage goHome() {
        click(OVERFLOW);
        click(id("page_home"));
        MainPage main = new MainPage(driver);
        main.awaitMain();
        return main;
    }
}
