package org.wikipedia.testing.utils;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.OutputType;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class MobileFailureDiagnostics {
    private MobileFailureDiagnostics() {
    }

    public static void save(AndroidDriver driver, ITestResult result) {
        Path directory;
        try {
            Path root = Path.of("build", "ui-diagnostics", "android");
            Files.createDirectories(root);
            directory = Files.createTempDirectory(root, result.getMethod().getMethodName() + "-");
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot create Android diagnostics: " + e.getMessage());
            return;
        }
        try {
            String pageSource = driver.getPageSource();
            if (pageSource != null) {
                Path page = directory.resolve("page.xml");
                Files.writeString(page, pageSource);
                AllureAttachments.attachFile(page, "text/plain");
            } else {
                System.err.println("Cannot save Android page source: empty response");
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot save Android page source: " + e.getMessage());
        }
        try {
            Path screenshot = directory.resolve("screenshot.png");
            Files.write(screenshot, driver.getScreenshotAs(OutputType.BYTES));
            AllureAttachments.attachFile(screenshot, "image/png");
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot save Android screenshot: " + e.getMessage());
        }
    }
}
