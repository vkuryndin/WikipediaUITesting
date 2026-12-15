package org.wikipedia.testing.tests.web;

import org.openqa.selenium.WebDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.wikipedia.testing.drivers.WebDriverFactory;
import org.wikipedia.testing.steps.WebTestSteps;
import org.wikipedia.testing.utils.FailureDiagnostics;

public abstract class BaseWebTest {

    protected WebDriver driver;
    protected WebTestSteps steps;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        driver = WebDriverFactory.createDriver();
        steps = new WebTestSteps(driver);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (driver != null) {
            try {
                if (result.getStatus() == ITestResult.FAILURE) {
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
