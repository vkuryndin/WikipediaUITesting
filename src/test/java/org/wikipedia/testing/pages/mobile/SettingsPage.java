package org.wikipedia.testing.pages.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public final class SettingsPage extends BaseMobilePage {
    private static final By TITLE = By.xpath(within("toolbar") + "//*[@text='Settings']");
    private static final By LANGUAGES = By.xpath(within("recycler_view") + "//*[@resource-id='android:id/title' and @text='Wikipedia languages']");

    public SettingsPage(AndroidDriver driver) {
        super(driver);
    }

    public String getTitle() {
        return visible(TITLE).getText();
    }

    public boolean hasLanguageSetting() {
        return visible(LANGUAGES).isDisplayed();
    }
}
