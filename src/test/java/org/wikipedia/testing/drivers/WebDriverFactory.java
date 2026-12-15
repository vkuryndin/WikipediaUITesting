package org.wikipedia.testing.drivers;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.wikipedia.testing.config.TestConfig;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class WebDriverFactory {

    private static final String PROJECT_IDENTITY =
            "WikipediaUITestingBot/1.0 (educational testing; "
                    + "https://github.com/vkuryndin/WikipediaUITesting)";
    private static final Map<String, String> USER_AGENTS = new ConcurrentHashMap<>();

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

        String key = browser + ":" + headless + ":" + mobileEmulation;
        String userAgent = USER_AGENTS.computeIfAbsent(key,
                ignored -> identifyUserAgent(browser, headless, mobileEmulation));
        WebDriver driver = createBrowser(browser, headless, mobileEmulation, userAgent);

        try {
            if (!userAgent.equals(readUserAgent(driver))) {
                throw new IllegalStateException("Browser did not apply the project User-Agent");
            }
            driver.manage().timeouts().pageLoadTimeout(
                    Duration.ofSeconds(TestConfig.getPositiveInt("web.page.load.timeout.seconds")));
            driver.manage().window()
                    .setSize(new Dimension(width, height));
            return driver;
        } catch (RuntimeException e) {
            driver.quit();
            throw e;
        }
    }

    private static String identifyUserAgent(String browser, boolean headless, boolean mobileEmulation) {
        // Определяем исходный User-Agent перед посещением Wikipedia один раз для каждой конфигурации в пределах JVM.
        WebDriver probe = createBrowser(browser, headless, mobileEmulation, null);
        try {
            return readUserAgent(probe) + " " + PROJECT_IDENTITY;
        } finally {
            probe.quit();
        }
    }

    private static String readUserAgent(WebDriver driver) {
        Object value = ((JavascriptExecutor) driver).executeScript("return navigator.userAgent");
        if (!(value instanceof String userAgent) || userAgent.isBlank()) {
            throw new IllegalStateException("Browser User-Agent is unavailable");
        }
        return userAgent;
    }

    private static WebDriver createBrowser(String browser, boolean headless,
                                           boolean mobileEmulation, String userAgent) {
        return switch (browser) {
            case "chrome" -> createChromeDriver(headless, mobileEmulation, userAgent);
            case "firefox" -> createFirefoxDriver(headless, userAgent);
            case "edge" -> createEdgeDriver(headless, userAgent);
            default -> throw new IllegalArgumentException(
                    "Unsupported browser: " + browser);
        };
    }

    private static WebDriver createChromeDriver(boolean headless, boolean mobileEmulation,
                                                String userAgent) {
        ChromeOptions options = new ChromeOptions();

        if (headless) {
            options.addArguments("--headless=new");
        }

        if (mobileEmulation) {
            Map<String, Object> emulation = new HashMap<>(Map.of(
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
            if (userAgent != null) {
                emulation.put("userAgent", userAgent);
            }
            options.setExperimentalOption("mobileEmulation", emulation);
        } else if (userAgent != null) {
            options.addArguments("--user-agent=" + userAgent);
        }

        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver(boolean headless, String userAgent) {
        FirefoxOptions options = new FirefoxOptions();

        if (headless) {
            options.addArguments("-headless");
        }

        if (userAgent != null) {
            options.addPreference("general.useragent.override", userAgent);
        }

        return new FirefoxDriver(options);
    }

    private static WebDriver createEdgeDriver(boolean headless, String userAgent) {
        EdgeOptions options = new EdgeOptions();

        if (headless) {
            options.addArguments("--headless=new");
        }

        if (userAgent != null) {
            options.addArguments("--user-agent=" + userAgent);
        }

        return new EdgeDriver(options);
    }
}
