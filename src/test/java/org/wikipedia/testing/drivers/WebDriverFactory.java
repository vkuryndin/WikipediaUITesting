package org.wikipedia.testing.drivers;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.wikipedia.testing.config.TestConfig;

import java.util.Locale;
import java.util.Map;

public final class WebDriverFactory {

    private WebDriverFactory() {
    }

    public static WebDriver createDriver() {
        String browser = TestConfig.get("web.browser")
                .toLowerCase(Locale.ROOT);

        boolean headless = TestConfig.getBoolean("web.headless");
        boolean mobileEmulation = TestConfig.getBoolean("web.mobile.emulation");
        if (mobileEmulation && !"chrome".equals(browser)) {
            throw new IllegalArgumentException("Mobile emulation is supported only for Chrome");
        }

        int width = TestConfig.getPositiveInt("web.window.width");
        int height = TestConfig.getPositiveInt("web.window.height");

        WebDriver driver = switch (browser) {
            case "chrome" -> createChromeDriver(headless, mobileEmulation);
            case "firefox" -> createFirefoxDriver(headless);
            case "edge" -> createEdgeDriver(headless);
            default -> throw new IllegalArgumentException(
                    "Unsupported browser: " + browser);
        };

        try {
            driver.manage().window()
                    .setSize(new Dimension(width, height));
            return driver;
        } catch (RuntimeException e) {
            driver.quit();
            throw e;
        }
    }

    private static WebDriver createChromeDriver(boolean headless, boolean mobileEmulation) {
        ChromeOptions options = new ChromeOptions();

        if (headless) {
            options.addArguments("--headless=new");
        }

        if (mobileEmulation) {
            options.setExperimentalOption("mobileEmulation", Map.of(
                    "deviceMetrics", Map.of(
                            "width", TestConfig.getPositiveInt("web.mobile.width"),
                            "height", TestConfig.getPositiveInt("web.mobile.height"),
                            "pixelRatio", TestConfig.getPositiveInt("web.mobile.pixel.ratio"),
                            "mobile", true,
                            "touch", true
                    ),
                    "clientHints", Map.of(
                            "platform", "Android",
                            "mobile", true
                    )
            ));
        }

        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver(boolean headless) {
        FirefoxOptions options = new FirefoxOptions();

        if (headless) {
            options.addArguments("-headless");
        }

        return new FirefoxDriver(options);
    }

    private static WebDriver createEdgeDriver(boolean headless) {
        EdgeOptions options = new EdgeOptions();

        if (headless) {
            options.addArguments("--headless=new");
        }

        return new EdgeDriver(options);
    }
}
