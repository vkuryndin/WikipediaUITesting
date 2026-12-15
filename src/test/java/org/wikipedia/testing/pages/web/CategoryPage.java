package org.wikipedia.testing.pages.web;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class CategoryPage extends BaseWebPage {

    private static final By CATEGORY_ARTICLES = By.cssSelector("#mw-pages .mw-category-group a");

    public CategoryPage(WebDriver driver) {
        super(driver);
    }

    CategoryPage(WebDriver driver, WebDriverWait wait) {
        super(driver, wait);
    }

    public int getCategoryArticleCount() {
        return waitAllVisible(CATEGORY_ARTICLES).size();
    }
}
