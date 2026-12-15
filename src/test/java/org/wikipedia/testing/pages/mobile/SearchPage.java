package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

public final class SearchPage extends BaseMobilePage {
    private static final By INPUT = id("search_src_text");
    private static final By CLEAR = id("search_close_btn");
    private static final By RECENT = id("search_panel_recent");
    private static final By NO_RESULTS = By.xpath(within("fragment_search_results") + "//*[@text='No results']");

    public SearchPage(AndroidDriver driver) {
        super(driver);
    }

    public void search(String query) {
        WebElement input = visible(INPUT);
        // При открытии поиска поле уже находится в фокусе и отображает подсказку.
        if (!Boolean.parseBoolean(input.getAttribute("focused"))) {
            input.click();
        }
        String value = input.getText();
        if (!value.isEmpty() && !value.equals(input.getAttribute("hint"))) {
            input.clear();
        }
        input.sendKeys(query);
        hideKeyboard();
    }

    private By result(String title) {
        return By.xpath(within("fragment_search_results") + "//*[@text=" + literal(title) + "]");
    }

    public boolean hasResult(String title) {
        return awaitVisible(result(title));
    }

    public boolean hasNoResults() {
        return awaitVisible(NO_RESULTS);
    }

    public ArticlePage openResult(String title) {
        click(clickableText(within("fragment_search_results"), title));
        return new ArticlePage(driver);
    }

    public void clear() {
        click(CLEAR);
    }

    public boolean isCleared(String oldTitle) {
        invisible(result(oldTitle));
        invisible(CLEAR);
        visible(RECENT);
        return wait.until(d -> {
            WebElement input = d.findElement(INPUT);
            String value = input.getText();
            return value.isEmpty() || value.equals(input.getAttribute("hint"));
        });
    }
}
