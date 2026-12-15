package org.wikipedia.testing.tests.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import org.wikipedia.testing.drivers.MobileDriverFactory;
import org.wikipedia.testing.steps.MobileTestSteps;
import org.wikipedia.testing.utils.MobileFailureDiagnostics;
import org.wikipedia.testing.utils.MobileEnvironmentValidator;

public abstract class BaseMobileTest {
    protected AndroidDriver driver;
    protected MobileTestSteps steps;

    @BeforeSuite(alwaysRun = true)
    public void validateEnvironment() {
        MobileEnvironmentValidator.validate();
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        driver = MobileDriverFactory.createDriver();
        steps = new MobileTestSteps(driver);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (driver != null) {
            try {
                if (result.getStatus() == ITestResult.FAILURE) MobileFailureDiagnostics.save(driver, result);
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
