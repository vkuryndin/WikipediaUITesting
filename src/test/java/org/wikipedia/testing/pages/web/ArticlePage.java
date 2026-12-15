package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.wikipedia.testing.config.TestConfig;
import org.wikipedia.testing.pages.web.components.ArticleReferences;
import org.wikipedia.testing.pages.web.components.ArticleSections;
import org.wikipedia.testing.pages.web.components.LanguageMenu;
import org.wikipedia.testing.pages.web.components.MediaViewer;

public class ArticlePage extends BaseWebPage {

    private static final By ARTICLE_HEADING = By.id("firstHeading");
    private static final By DOCUMENT_ROOT = By.tagName("html");

    private final LanguageMenu languageMenu;
    private final ArticleSections sections;
    private final ArticleReferences references;
    private final MediaViewer mediaViewer;
    private final RevisionHistoryPage revisionHistory;
    private final CategoryPage categoryPage;

    public ArticlePage(WebDriver driver) {
        super(driver);
        languageMenu = new LanguageMenu(driver, wait);
        sections = new ArticleSections(driver, wait);
        references = new ArticleReferences(driver, wait);
        mediaViewer = new MediaViewer(driver, wait);
        revisionHistory = new RevisionHistoryPage(driver, wait);
        categoryPage = new CategoryPage(driver, wait);
    }

    public String getHeading() {
        return getText(ARTICLE_HEADING);
    }

    public void navigateBack() {
        driver.navigate().back();
    }

    public void navigateForward() {
        driver.navigate().forward();
    }

    public void clickArticleLink(String articleUrl) {
        click(By.cssSelector("p a[href='" + articleUrl + "']"));
    }

    public void openLanguageMenu() {
        languageMenu.open();
    }

    public void selectLanguage(String articleUrl) {
        languageMenu.select(articleUrl);
    }

    public String getDocumentLanguage() {
        return waitPresent(DOCUMENT_ROOT).getDomAttribute("lang");
    }

    public void navigateToSection(String sectionId) {
        sections.navigateTo(sectionId);
    }

    public String getSectionHeading(String sectionId) {
        return sections.getHeading(sectionId);
    }

    public String navigateToReference(String referencePrefix) {
        return references.navigateTo(referencePrefix);
    }

    public String getReferenceText(String referenceId) {
        return references.getReferenceText(referenceId);
    }

    public void navigateToTab(String tabUrl) {
        clickFirstVisible(By.cssSelector("a[href='" + tabUrl + "']"));
        waitForUrl(TestConfig.getHttpOrigin("web.article.base.url") + tabUrl);
    }

    public boolean hasRevisions() {
        return revisionHistory.hasRevisions();
    }

    public boolean hasCategoryArticles() {
        return categoryPage.hasCategoryArticles();
    }

    public void openMedia(String fileName) {
        mediaViewer.open(fileName);
    }

    public boolean isMediaViewerDisplayed() {
        return mediaViewer.isDisplayed();
    }

    public boolean isMediaImageDisplayed() {
        return mediaViewer.isImageDisplayed();
    }

    public void closeMediaViewer() {
        mediaViewer.close();
    }

    public boolean isMobileInterface() {
        return isMinerva();
    }
}
