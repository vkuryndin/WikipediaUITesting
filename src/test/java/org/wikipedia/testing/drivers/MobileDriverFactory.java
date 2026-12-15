package org.wikipedia.testing.drivers;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import org.wikipedia.testing.config.TestConfig;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

public final class MobileDriverFactory {
    private MobileDriverFactory() {
    }

    public static AndroidDriver createDriver() {
        UiAutomator2Options options = new UiAutomator2Options();
        options.setPlatformName(TestConfig.get("mobile.platform.name"));
        options.setAutomationName(TestConfig.get("mobile.automation.name"));
        options.setDeviceName(TestConfig.get("mobile.device.name"));
        options.setUdid(TestConfig.get("mobile.udid"));
        options.setAppPackage(TestConfig.get("mobile.app.package"));
        options.setAppWaitActivity(TestConfig.get("mobile.app.wait.activity"));
        options.setNewCommandTimeout(Duration.ofSeconds(
                TestConfig.getPositiveInt("mobile.new.command.timeout.seconds")));
        // Сохраняем настройки языка и результаты первоначальной настройки приложения между сессиями.
        options.setNoReset(true);
        options.setCapability("appium:settings[waitForIdleTimeout]",
                TestConfig.getPositiveInt("mobile.wait.for.idle.timeout.ms"));
        options.setCapability("appium:disableWindowAnimation", true);
        options.setCapability("appium:forceAppLaunch", true);
        options.setCapability("appium:shouldTerminateApp", true);
        try {
            return new AndroidDriver(URI.create(TestConfig.getHttpUrl("mobile.appium.url")).toURL(), options);
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Invalid Appium server URL", e);
        }
    }
}
