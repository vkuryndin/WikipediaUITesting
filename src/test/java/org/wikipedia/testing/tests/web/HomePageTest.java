package org.wikipedia.testing.tests.web;

import org.testng.annotations.Test;
import org.wikipedia.testing.pages.web.HomePage;

import static org.testng.Assert.assertTrue;

public class HomePageTest extends BaseWebTest {

    @Test(description = "Verify Wikipedia home page elements", groups = {"smoke", "regression"})
    public void shouldDisplayHomePageElements() {
        HomePage homePage = steps.openHomePage();

        assertTrue(homePage.isSearchInputDisplayed(), "Search input is not displayed");

        assertTrue(homePage.isSearchButtonDisplayed(), "Search button is not displayed");

        assertTrue(homePage.isLanguageSelectorDisplayed(), "Language selector is not displayed");
    }
}
