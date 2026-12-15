package org.wikipedia.testing.pages.web.components;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/** Скрывает баннеры сбора пожертвований, мешающие выполнению веб-тестов. */
public final class DonationBanner {

    private static final String SUPPRESS_SCRIPT = """
            const id = 'wikipedia-ui-testing-donation-style';
            if (!document.getElementById(id)) {
                const style = document.createElement('style');
                style.id = id;
                style.textContent = `
                    #centralNotice.cn-fundraising,
                    #centralNotice:has(.frb),
                    body#www-wikipedia-org .banner.banner-overlay:has(.overlay-banner),
                    body#www-wikipedia-org .overlay-banner {
                        display: none !important;
                        visibility: hidden !important;
                        pointer-events: none !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(style);
            }
            """;

    private DonationBanner() {
    }

    public static void suppress(WebDriver driver) {
        // Добавленный CSS скрывает и те баннеры пожертвований, которые появляются после загрузки страницы.
        // CSS применяется только к баннерам. Для действий с проверяемыми элементами используем Selenium.
        ((JavascriptExecutor) driver).executeScript(SUPPRESS_SCRIPT);
    }
}
