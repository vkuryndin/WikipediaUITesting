package org.wikipedia.testing.tests.mobile;

import io.appium.java_client.android.AndroidDriver;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import org.wikipedia.testing.config.TestConfig;
import org.wikipedia.testing.drivers.MobileDriverFactory;
import org.wikipedia.testing.steps.MobileTestSteps;
import org.wikipedia.testing.utils.MobileFailureDiagnostics;
import org.wikipedia.testing.utils.MobileEnvironmentValidator;

public abstract class BaseMobileTest {
    protected AndroidDriver driver;
    protected MobileTestSteps steps;
    private boolean firstMethod;

    @BeforeSuite(alwaysRun = true)
    public void validateEnvironment() {
        MobileEnvironmentValidator.validate();
    }

    @BeforeClass(alwaysRun = true)
    public void setUpClass() {
        driver = MobileDriverFactory.createDriver();
        steps = new MobileTestSteps(driver);
        firstMethod = true;
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        if (driver == null) {
            throw new SkipException("Appium session was not created; see setUpClass failure");
        }
        if (firstMethod) {
            firstMethod = false;
            return;
        }
        // Перезапускаем приложение между тестами, сохраняя текущую сессию Appium.
        // Данные приложения, настройки языка и результаты первоначальной настройки сохраняются.
        String appPackage = TestConfig.get("mobile.app.package");
        driver.terminateApp(appPackage);
        driver.activateApp(appPackage);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (driver != null && result.getStatus() == ITestResult.FAILURE) {
            MobileFailureDiagnostics.save(driver, result);
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDownClass() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
                steps = null;
            }
        }
    }
}
