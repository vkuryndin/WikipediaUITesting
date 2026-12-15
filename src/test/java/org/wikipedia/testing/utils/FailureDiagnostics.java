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

            saveFile(directory.resolve("page.html"),
                    path -> Files.writeString(path, Objects.requireNonNull(
                            driver.getPageSource(), "Page source is unavailable")));
            saveFile(directory.resolve("screenshot.png"),
                    path -> Files.write(path, ((TakesScreenshot) driver)
                            .getScreenshotAs(OutputType.BYTES)));
            saveFile(directory.resolve("url.txt"),
                    path -> Files.writeString(path, Objects.requireNonNull(
                            driver.getCurrentUrl(), "Current URL is unavailable")));
        } catch (IOException | RuntimeException e) {
            System.err.println("Failed to create diagnostics directory: " + e.getMessage());
        }
    }

    private static void saveFile(Path path, FileWriter writer) {
        try {
            writer.write(path);
            String contentType = path.toString().endsWith(".png")
                    ? "image/png" : "text/plain";
            AllureAttachments.attachFile(path, contentType);
        } catch (IOException | RuntimeException e) {
            System.err.println("Failed to save diagnostics " + path + ": " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface FileWriter {
        void write(Path path) throws IOException;
    }
}
