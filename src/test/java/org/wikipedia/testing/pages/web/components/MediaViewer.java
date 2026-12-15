package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.wikipedia.testing.pages.web.BaseWebPage;

public final class MediaViewer extends BaseWebPage {

    private static final By VIEWER = By.className("mw-mmv-wrapper");
    private static final By IMAGE = By.cssSelector(".mw-mmv-image, .mmv-lightbox-image__el");
    private static final By CLOSE_BUTTON =
            By.cssSelector("button.mw-mmv-close, button.mmv-lightbox-close");

    public MediaViewer(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public void open(String fileName) {
        click(By.cssSelector("a.mw-file-description[href$='/File:" + fileName + "']"));
        waitForUrlContaining("#/media/File:" + fileName);
    }

    public boolean isDisplayed() {
        return waitVisible(VIEWER).isDisplayed();
    }

    public boolean isImageDisplayed() {
        return waitVisible(IMAGE).isDisplayed();
    }

    public void close() {
        click(CLOSE_BUTTON);
        waitInvisible(VIEWER);
        wait.until(d -> {
            String currentUrl = d.getCurrentUrl();
            return currentUrl != null && !currentUrl.contains("#/media/");
        });
    }
}
