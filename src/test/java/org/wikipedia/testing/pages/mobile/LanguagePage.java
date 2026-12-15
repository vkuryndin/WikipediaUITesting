package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public final class LanguagePage extends BaseMobilePage {
    private static final By TITLE = text("Other languages");
    private static final By SEARCH = By.xpath("//*[@content-desc='Search']/ancestor-or-self::*[@clickable='true'][1]");
    private static final By INPUT = By.className("android.widget.EditText");

    public LanguagePage(AndroidDriver driver) {
        super(driver);
        visible(TITLE);
    }

    public ArticlePage selectLanguage(String language) {
        click(SEARCH);
        enter(INPUT, language);
        click(clickableText("/hierarchy", language));
        return new ArticlePage(driver);
    }
}
