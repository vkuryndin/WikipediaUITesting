package org.wikipedia.testing.tests.web;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.wikipedia.testing.pages.web.ArticlePage;
import org.wikipedia.testing.pages.web.HomePage;
import org.wikipedia.testing.pages.web.SearchResultsPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.wikipedia.testing.data.WikipediaTestData.ARTICLE_URL_PREFIX;
import static org.wikipedia.testing.data.WikipediaTestData.JAVA_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.JAVA_URL;
import static org.wikipedia.testing.data.WikipediaTestData.NONEXISTENT_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.NO_RESULTS_MESSAGE;
import static org.wikipedia.testing.data.WikipediaTestData.PYTHON_QUERY;
import static org.wikipedia.testing.data.WikipediaTestData.PYTHON_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.PYTHON_URL;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_TITLE;

public class SearchTest extends BaseWebTest {

    @DataProvider(name = "searchQueries")
    public Object[][] searchQueries() {
        return new Object[][]{
                {SELENIUM_TITLE, SELENIUM_TITLE},
                {JAVA_TITLE, JAVA_TITLE},
                {PYTHON_TITLE, PYTHON_TITLE}
        };
    }

    @Test(
            description = "Verify article search by exact title",
            dataProvider = "searchQueries",
            groups = {"smoke", "regression"}
    )
    public void shouldFindArticle(
            String query, String expectedHeading) {

        ArticlePage articlePage = steps.openArticle(query);

        assertTrue(articlePage.isHeadingDisplayed(), "Article heading is not displayed");

        assertEquals(articlePage.getHeading(), expectedHeading, "Unexpected article heading");

        assertTrue(articlePage.getCurrentUrl().startsWith(ARTICLE_URL_PREFIX), "Unexpected article URL");
    }

    @Test(description = "Verify search for a nonexistent article", groups = {"regression"})
    public void shouldDisplayNoResultsForNonexistentArticle() {
        HomePage homePage = steps.openHomePage();
        homePage.search(NONEXISTENT_TITLE);

        SearchResultsPage resultsPage = new SearchResultsPage(driver);

        assertTrue(resultsPage.isSearchResultsDisplayed(), "Search results page is not displayed");

        assertTrue(resultsPage.isNoResultsMessageDisplayed(), "No results message is not displayed");

        assertEquals(resultsPage.getNoResultsMessage(), NO_RESULTS_MESSAGE, "Unexpected search results message");
    }

    @Test(description = "Verify search suggestions and article navigation", groups = {"regression"})
    public void shouldDisplaySuggestionsAndOpenArticle() {
        HomePage homePage = steps.openHomePage();
        homePage.enterSearchQuery(PYTHON_QUERY);

        assertTrue(homePage.isSuggestionsDropdownDisplayed(), "Search suggestions dropdown is not displayed");

        assertTrue(
                homePage.getSuggestionTitles()
                        .contains(PYTHON_TITLE),
                "Expected article is missing from search suggestions"
        );

        homePage.selectSuggestion(PYTHON_TITLE);

        ArticlePage articlePage = new ArticlePage(driver);

        assertEquals(articlePage.getHeading(), PYTHON_TITLE, "Unexpected article heading");

        assertEquals(articlePage.getCurrentUrl(), PYTHON_URL, "Unexpected article URL");
    }

    @Test(description = "Verify article search using Enter key", groups = {"regression"})
    public void shouldSearchUsingEnterKey() {
        HomePage homePage = steps.openHomePage();
        homePage.searchUsingEnter(JAVA_TITLE);

        ArticlePage articlePage = new ArticlePage(driver);

        assertEquals(articlePage.getHeading(), JAVA_TITLE, "Unexpected article heading");

        assertEquals(articlePage.getCurrentUrl(), JAVA_URL, "Unexpected article URL");
    }

    @Test(description = "Verify clearing search query and suggestions", groups = {"regression"})
    public void shouldClearSearchQueryAndHideSuggestions() {
        HomePage homePage = steps.openHomePage();

        String initialUrl = driver.getCurrentUrl();

        homePage.enterSearchQuery(PYTHON_QUERY);

        assertTrue(homePage.isSuggestionsDropdownDisplayed(), "Search suggestions are not displayed");

        assertTrue(homePage.getSuggestionTitles().contains(PYTHON_TITLE), "Expected suggestion is missing");

        homePage.clearSearchQuery();

        assertEquals(homePage.getSearchQuery(), "", "Search field is not empty");

        assertTrue(homePage.areSuggestionsHidden(), "Search suggestions are still displayed");

        assertEquals(driver.getCurrentUrl(), initialUrl, "Unexpected navigation after clearing search");
    }
}
