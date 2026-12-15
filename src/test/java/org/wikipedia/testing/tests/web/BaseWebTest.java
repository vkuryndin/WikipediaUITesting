package org.wikipedia.testing.tests.web;

import io.qameta.allure.Allure;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.wikipedia.testing.drivers.WebDriverFactory;
import org.wikipedia.testing.steps.WebTestSteps;
import org.wikipedia.testing.utils.FailureDiagnostics;

public abstract class BaseWebTest {

    private static boolean rateLimited;

    protected WebDriver driver;
    protected WebTestSteps steps;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        if (rateLimited) {
            throw new SkipException("Wikimedia returned HTTP 429 earlier in this test process; further requests stopped.");
        }
        driver = WebDriverFactory.createDriver();
        steps = new WebTestSteps(driver);
    }

    private void recordRateLimit() {
        try {
            if ("Wikimedia Error".equals(driver.getTitle())
                    && driver.findElement(By.tagName("body")).getText().contains("429, Too many requests")) {
                rateLimited = true;
                Allure.attachment(
                        "External service status",
                        "Wikimedia returned HTTP 429. Further requests in this test process are stopped."
                );
            }
        } catch (WebDriverException ignored) {
            // Preserve the original failure if the browser is no longer available.
        }
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (driver != null) {
            try {
                if (result.getStatus() == ITestResult.FAILURE) {
                    recordRateLimit();
                    FailureDiagnostics.save(driver, result);
                }
            } finally {
                try {
                    driver.quit();
                } finally {
                    driver = null;
                    steps = null;
                }
            }
        }
    }
}
