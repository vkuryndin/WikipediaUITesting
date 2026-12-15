package org.wikipedia.testing.tests.api;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.wikipedia.testing.api.WikipediaApiClient;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;
import static org.wikipedia.testing.data.WikipediaTestData.JAVA_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.NONEXISTENT_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_RU_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_TITLE;

public final class WikipediaApiTest {

    private WikipediaApiClient api;

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        api = new WikipediaApiClient();
    }

    @Test(description = "Search for an existing article via API", groups = {"smoke", "regression"})
    public void shouldFindArticle() {
        api.query(Map.of(
                        "list", "search",
                        "srsearch", JAVA_TITLE,
                        "srnamespace", 0,
                        "srlimit", 20))
                .body("query.search.title", hasItem(JAVA_TITLE));
    }

    @Test(description = "Retrieve an existing article via API", groups = {"smoke", "regression"})
    public void shouldRetrieveArticle() {
        Map<String, Object> page = api.query(Map.of(
                        "titles", JAVA_TITLE,
                        "prop", "info|extracts",
                        "exintro", 1,
                        "explaintext", 1))
                .body("query.pages.size()", equalTo(1))
                .body("query.pages[0].title", equalTo(JAVA_TITLE))
                .body("query.pages[0].ns", equalTo(0))
                .body("query.pages[0].missing", nullValue())
                .body("query.pages[0].contentmodel", equalTo("wikitext"))
                .body("query.pages[0].extract", not(blankOrNullString()))
                .extract().jsonPath().getMap("query.pages[0]");
        positiveId(page.get("pageid"), "Article ID");
    }

    @Test(description = "Retrieve a missing article via API", groups = {"regression"})
    public void shouldReportMissingArticle() {
        api.query(Map.of("titles", NONEXISTENT_TITLE))
                .body("query.pages.size()", equalTo(1))
                .body("query.pages[0].title", equalTo(NONEXISTENT_TITLE))
                .body("query.pages[0].missing", equalTo(true))
                .body("query.pages[0].pageid", nullValue());
    }

    @Test(description = "Retrieve a Russian language link via API", groups = {"regression"})
    public void shouldRetrieveRussianLanguageLink() {
        api.query(Map.of(
                        "titles", SELENIUM_TITLE,
                        "prop", "langlinks",
                        "lllang", "ru"))
                .body("query.pages.size()", equalTo(1))
                .body("query.pages[0].title", equalTo(SELENIUM_TITLE))
                .body("query.pages[0].langlinks.size()", equalTo(1))
                .body("query.pages[0].langlinks[0].lang", equalTo("ru"))
                .body("query.pages[0].langlinks[0].title", equalTo(SELENIUM_RU_TITLE));
    }

    @Test(description = "Retrieve article revision history via API", groups = {"regression"})
    public void shouldRetrieveRevisionHistory() {
        List<Map<String, Object>> revisions = api.query(Map.of(
                        "titles", JAVA_TITLE,
                        "prop", "revisions",
                        "rvprop", "ids|timestamp",
                        "rvlimit", 5,
                        "rvdir", "older"))
                .body("query.pages.size()", equalTo(1))
                .body("query.pages[0].title", equalTo(JAVA_TITLE))
                .extract().jsonPath().getList("query.pages[0].revisions");

        assertNotNull(revisions, "Revision history is missing");
        assertEquals(revisions.size(), 5, "Expected five recent revisions");
        Set<Long> revisionIds = new HashSet<>();
        Instant previous = null;
        for (Map<String, Object> revision : revisions) {
            long id = positiveId(revision.get("revid"), "Revision ID");
            assertTrue(revisionIds.add(id), "Duplicate revision ID: " + id);
            Object timestamp = revision.get("timestamp");
            assertTrue(timestamp instanceof String, "Revision timestamp is missing: " + id);
            Instant current = Instant.parse((String) timestamp);
            assertTrue(previous == null || !current.isAfter(previous),
                    "Revisions are not in descending timestamp order");
            previous = current;
        }
    }

    private static long positiveId(Object value, String name) {
        assertTrue(value instanceof Number, name + " is missing or invalid: " + value);
        long id = ((Number) value).longValue();
        assertTrue(id > 0, name + " must be positive: " + id);
        return id;
    }
}
