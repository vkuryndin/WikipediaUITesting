package org.wikipedia.testing.tests.web;

import org.testng.SkipException;
import org.testng.annotations.Test;
import org.wikipedia.testing.config.TestConfig;
import org.wikipedia.testing.pages.web.ArticlePage;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.wikipedia.testing.data.WikipediaTestData.CATEGORY_PATH;
import static org.wikipedia.testing.data.WikipediaTestData.CATEGORY_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.HISTORY_SECTION;
import static org.wikipedia.testing.data.WikipediaTestData.PYTHON_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.PYTHON_URL;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_DISCUSSION_PATH;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_DISCUSSION_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_HISTORY_SECTION_URL;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_MEDIA_FILE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_MEDIA_FRAGMENT;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_PATH;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_REFERENCE_ID;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_REFERENCE_TEXT;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_REFERENCE_URL;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_REVISION_PATH;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_REVISION_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_RU_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_RU_URL;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_TITLE;
import static org.wikipedia.testing.data.WikipediaTestData.SELENIUM_URL;

public class ArticleNavigationTest extends BaseWebTest {

    @Test(description = "Verify navigation between Wikipedia articles", groups = {"regression"})
    public void shouldNavigateBetweenArticles() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected source article heading");

        String targetUrl = PYTHON_URL;

        articlePage.clickArticleLink(targetUrl);

        assertEquals(articlePage.getHeading(), PYTHON_TITLE, "Unexpected target article heading");

        assertEquals(articlePage.getCurrentUrl(), targetUrl, "Unexpected target article URL");
    }

    @Test(description = "Verify switching article language", groups = {"regression"})
    public void shouldSwitchArticleLanguage() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected source article heading");

        assertEquals(articlePage.getDocumentLanguage(), "en", "Unexpected source article language");

        String targetUrl = SELENIUM_RU_URL;

        articlePage.openLanguageMenu();
        articlePage.selectLanguage(targetUrl);

        assertEquals(articlePage.getHeading(), SELENIUM_RU_TITLE, "Unexpected translated article heading");

        assertEquals(articlePage.getCurrentUrl(), targetUrl, "Unexpected translated article URL");

        assertEquals(articlePage.getDocumentLanguage(), "ru", "Unexpected translated article language");
    }

    @Test(description = "Verify browser back and forward navigation", groups = {"regression"})
    public void shouldNavigateBackAndForward() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected source article heading");

        String sourceUrl = articlePage.getCurrentUrl();

        assertEquals(sourceUrl, SELENIUM_URL, "Unexpected source article URL");
        String targetUrl = PYTHON_URL;

        articlePage.clickArticleLink(targetUrl);

        assertEquals(articlePage.getHeading(), PYTHON_TITLE);
        assertEquals(articlePage.getCurrentUrl(), targetUrl);

        driver.navigate().back();

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE);
        assertEquals(articlePage.getCurrentUrl(), sourceUrl);

        driver.navigate().forward();

        assertEquals(articlePage.getHeading(), PYTHON_TITLE);
        assertEquals(articlePage.getCurrentUrl(), targetUrl);
    }

    @Test(description = "Verify article table of contents navigation", groups = {"regression"})
    public void shouldNavigateToArticleSection() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        articlePage.navigateToSection(HISTORY_SECTION);

        assertEquals(
                articlePage.getSectionHeading(HISTORY_SECTION),
                HISTORY_SECTION,
                "Unexpected section heading"
        );

        if (!articlePage.isMobileInterface()) {
            assertEquals(articlePage.getCurrentUrl(), SELENIUM_HISTORY_SECTION_URL);
        }
    }

    @Test(description = "Verify navigation from citation to reference", groups = {"regression"})
    public void shouldNavigateToReference() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        String referenceId = SELENIUM_REFERENCE_ID;

        articlePage.navigateToReference(referenceId);

        assertTrue(
                articlePage.getReferenceText(referenceId)
                        .contains(SELENIUM_REFERENCE_TEXT),
                "Unexpected reference content"
        );

        if (articlePage.isMobileInterface()) {
            assertEquals(articlePage.getCurrentUrl(), SELENIUM_URL);
        } else {
            assertEquals(articlePage.getCurrentUrl(), SELENIUM_REFERENCE_URL);
        }
    }

    @Test(description = "Verify navigation between article and discussion", groups = {"regression"})
    public void shouldNavigateToDiscussionAndBack() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        articlePage.navigateToTab(SELENIUM_DISCUSSION_PATH);

        assertEquals(articlePage.getHeading(), SELENIUM_DISCUSSION_TITLE, "Unexpected discussion heading");

        articlePage.navigateToTab(SELENIUM_PATH);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading after returning");
    }

    @Test(description = "Verify article revision history", groups = {"regression"})
    public void shouldDisplayArticleRevisionHistory() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        articlePage.navigateToTab(SELENIUM_REVISION_PATH);

        assertEquals(articlePage.getHeading(), SELENIUM_REVISION_TITLE, "Unexpected revision history heading");

        assertTrue(articlePage.getRevisionCount() > 0, "Article revision history is empty");
    }

    @Test(description = "Verify navigation to article category", groups = {"regression"})
    public void shouldNavigateToArticleCategory() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        if (TestConfig.getBoolean("web.mobile.emulation")
                && articlePage.isMobileInterface()) {
            throw new SkipException(
                    "Category navigation is unavailable in standard mobile view"
            );
        }

        articlePage.navigateToTab(CATEGORY_PATH);

        assertEquals(articlePage.getHeading(), CATEGORY_TITLE, "Unexpected category heading");

        assertTrue(articlePage.getCategoryArticleCount() > 0, "Category article list is empty");
    }

    @Test(description = "Verify article media viewer", groups = {"regression"})
    public void shouldOpenAndCloseMediaViewer() {
        ArticlePage articlePage = steps.openArticle(SELENIUM_TITLE);

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Unexpected article heading");

        String articleUrl = articlePage.getCurrentUrl();

        articlePage.openMedia(SELENIUM_MEDIA_FILE);

        assertTrue(articlePage.isMediaViewerDisplayed(), "Media viewer is not displayed");

        assertTrue(articlePage.isMediaImageDisplayed(), "Media image container is not displayed");

        assertEquals(
                articlePage.getCurrentUrl(),
                articleUrl + SELENIUM_MEDIA_FRAGMENT,
                "Unexpected media viewer URL"
        );

        articlePage.closeMediaViewer();

        assertEquals(articlePage.getHeading(), SELENIUM_TITLE, "Article heading is not restored");

        assertEquals(articlePage.getCurrentUrl(), articleUrl, "Article URL is not restored");
    }
}
