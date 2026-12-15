package org.wikipedia.testing.tests.mobile;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.wikipedia.testing.pages.mobile.SearchPage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.wikipedia.testing.data.MobileTestData.JAVASCRIPT_TITLE;
import static org.wikipedia.testing.data.MobileTestData.JAVA_QUERY;
import static org.wikipedia.testing.data.MobileTestData.JAVA_TITLE;
import static org.wikipedia.testing.data.MobileTestData.NO_RESULTS_QUERY;

public final class MobileSearchTest extends BaseMobileTest {
    @DataProvider(name = "articleQueries")
    public Object[][] articleQueries() {
        return new Object[][] {{JAVA_QUERY, JAVA_TITLE}, {JAVASCRIPT_TITLE, JAVASCRIPT_TITLE}};
    }

    @Test(description = "Search for an existing article", dataProvider = "articleQueries", groups = {"smoke", "regression"})
    public void shouldFindArticle(String query, String title) {
        assertTrue(steps.search(query).hasResult(title), "Expected article is missing from search results");
    }

    @Test(description = "Search without matches", groups = {"regression"})
    public void shouldShowNoResults() {
        assertTrue(steps.search(NO_RESULTS_QUERY).hasNoResults(), "No results message is not displayed");
    }

    @Test(description = "Clear a search query", groups = {"regression"})
    public void shouldClearQuery() {
        SearchPage search = steps.search(JAVA_QUERY);
        assertTrue(search.hasResult(JAVA_TITLE));
        search.clear();
        assertTrue(search.isCleared(JAVA_TITLE), "Previous query or results remain visible");
    }

    @Test(description = "Open an article from search results", groups = {"smoke", "regression"})
    public void shouldOpenArticle() {
        assertEquals(steps.search(JAVA_QUERY).openResult(JAVA_TITLE).getHeading(JAVA_TITLE), JAVA_TITLE);
    }
}
