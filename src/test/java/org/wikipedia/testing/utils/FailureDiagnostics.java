package org.wikipedia.testing.utils;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.wikipedia.testing.config.TestConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class FailureDiagnostics {

    private static final String RUN_ID = UUID.randomUUID().toString();

    private FailureDiagnostics() {
    }

    public static void save(WebDriver driver, ITestResult result) {
        try {
            String browser = TestConfig.get("web.browser").toLowerCase(Locale.ROOT);
            String mode = TestConfig.getBoolean("web.mobile.emulation") ? "mobile" : "desktop";
            Path runDirectory = Path.of("build", "ui-diagnostics", browser + "-" + mode, RUN_ID);
            Files.createDirectories(runDirectory);
            Path directory = Files.createTempDirectory(runDirectory,
                    result.getMethod().getMethodName() + "-");

            AllureAttachments.saveFile(directory.resolve("page.html"), "text/plain",
                    path -> Files.writeString(path, Objects.requireNonNull(
                            driver.getPageSource(), "Page source is unavailable")));
            AllureAttachments.saveFile(directory.resolve("screenshot.png"), "image/png",
                    path -> Files.write(path, ((TakesScreenshot) driver)
                            .getScreenshotAs(OutputType.BYTES)));
            AllureAttachments.saveFile(directory.resolve("url.txt"), "text/plain",
                    path -> Files.writeString(path, Objects.requireNonNull(
                            driver.getCurrentUrl(), "Current URL is unavailable")));
        } catch (IOException | RuntimeException e) {
            System.err.println("Failed to create diagnostics directory: " + e.getMessage());
        }
    }

}
