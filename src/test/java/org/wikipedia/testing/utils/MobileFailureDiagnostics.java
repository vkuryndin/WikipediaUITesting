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
            Files.writeString(directory.resolve("page.xml"), driver.getPageSource());
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot save Android page source: " + e.getMessage());
        }
        try {
            Files.write(directory.resolve("screenshot.png"), driver.getScreenshotAs(OutputType.BYTES));
        } catch (IOException | RuntimeException e) {
            System.err.println("Cannot save Android screenshot: " + e.getMessage());
        }
    }
}
