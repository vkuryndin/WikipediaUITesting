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
        AllureAttachments.saveFile(directory.resolve("page.xml"), "text/plain", path -> {
            String pageSource = driver.getPageSource();
            if (pageSource == null) {
                throw new IllegalStateException("Android page source is unavailable");
            }
            Files.writeString(path, pageSource);
        });
        AllureAttachments.saveFile(directory.resolve("screenshot.png"), "image/png",
                path -> Files.write(path, driver.getScreenshotAs(OutputType.BYTES)));
    }
}
