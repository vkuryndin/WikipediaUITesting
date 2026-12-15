# Тестирование Wikipedia

Набор проверяет публичные веб-страницы Wikipedia, официальное Android-приложение и MediaWiki Action API. В сценариях используются реальные статьи и ответы сервиса. Подготовка окружения описана в [SETUP.md](SETUP.md), автоматизация — в [CI.md](CI.md).

## Состав автоматизированных тестов

| Набор | Тестовые классы | Методы `@Test` | Тестовые сценарии | Smoke-тесты |
|---|---:|---:|---:|---:|
| Web UI (`test`) | 3 | 15 | 17 | 4 |
| Mobile UI (`mobileTest`) | 3 | 10 | 11 | 4 |
| API (`apiTest`) | 1 | 5 | 5 | 2 |
| **Всего** | **7** | **30** | **33** | **10** |

Все методы включены в `regression`. Группа `smoke` охватывает главную страницу, базовый поиск в веб- и мобильном интерфейсах, открытие статьи и настроек Android, поиск и получение статьи через API. Без выбора группы выполняется полный набор. Параметризация `@DataProvider` позволяет одному тестовому методу выполняться с несколькими наборами данных: три варианта веб-поиска и два варианта мобильного поиска. Поэтому 30 методов образуют 33 сценария выполнения.

## Web UI

Общие предусловия: доступ к Wikipedia, установленный браузер и валидная конфигурация. Перед каждым методом создаётся новая браузерная сессия; начальная страница открывается в самом сценарии. Для сценариев навигации исходной статьёй служит `Selenium (software)`.

### Проверка главной страницы (HomePageTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldDisplayHomePageElements` | smoke, regression | Открыть главную страницу Wikipedia | Видны поле поиска, кнопка поиска и выбор языка |

### Тестирование поиска (SearchTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldFindArticle` | smoke, regression | Открыть главную, выполнить поиск по точному заголовку Selenium, Java или Python (три запуска) | Заголовок совпадает с ожидаемым, URL начинается с `https://en.wikipedia.org/wiki/` |
| `shouldDisplayNoResultsForNonexistentArticle` | regression | Ввести `WikipediaUITestingNonexistent987654321` и выполнить поиск | Страница результатов отображается; сообщение `There were no results matching the query.` |
| `shouldDisplaySuggestionsAndOpenArticle` | regression | Ввести `Python`, дождаться подсказок, выбрать `Python (programming language)` | Подсказка присутствует; заголовок и URL открытой статьи совпадают с ожидаемыми |
| `shouldSearchUsingEnterKey` | regression | Ввести `Java (programming language)` и нажать Enter | Открыта статья Java с точным заголовком и URL |
| `shouldClearSearchQueryAndHideSuggestions` | regression | Ввести `Python`, проверить наличие подсказок, очистить поле | Поле пустое, подсказки скрыты, URL главной страницы сохранён |

### Навигация и работа со статьями (ArticleNavigationTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldNavigateBetweenArticles` | regression | Открыть Selenium, проверить исходный заголовок, перейти по ссылке Python | Заголовок и URL статьи Python совпадают с ожидаемыми |
| `shouldSwitchArticleLanguage` | regression | Открыть английскую статью Selenium, выбрать русскую версию в меню языка | Заголовок Selenium, русский URL и язык документа `ru`; исходный язык `en` |
| `shouldNavigateBackAndForward` | regression | Открыть Selenium, перейти в Python, выполнить Back и Forward браузера | При каждом переходе соответствуют заголовок и URL |
| `shouldNavigateToArticleSection` | regression | Из статьи Selenium перейти к `History` | Заголовок раздела History; для настольного интерфейса проверяется URL с `#History` |
| `shouldNavigateToReference` | regression | Перейти по сноске с префиксом `cite_note-selenium_dev-` | Текст ссылки содержит `The Selenium Browser Automation Project`; URL соответствует интерфейсу: исходная статья в Minerva, якорь сноски на desktop |
| `shouldNavigateToDiscussionAndBack` | regression | Перейти из Selenium в Talk и обратно | Заголовок обсуждения `Talk:Selenium (software)` и восстановленный заголовок статьи |
| `shouldDisplayArticleRevisionHistory` | regression | Открыть историю изменений Selenium | Заголовок `Selenium (software): Revision history`, есть записи изменений |
| `shouldNavigateToArticleCategory` | regression | Открыть Selenium и перейти в категорию Software testing tools | Заголовок категории, непустой список статей; при эмуляции Chrome и Minerva сценарий условно пропускается |
| `shouldOpenAndCloseMediaViewer` | regression | Открыть `Selenium_logo.svg`, проверить viewer и закрыть его | Контейнер изображения и viewer видимы, URL содержит ожидаемый медиафрагмент; после закрытия восстановлены заголовок и исходный URL |

В настольном интерфейсе переход к разделу осуществляется через оглавление с проверкой якоря URL, а в Minerva раскрывается соответствующий блок статьи. При переходе по сноске в Minerva проверяется содержимое панели источника и сохранение URL статьи; в настольном интерфейсе проверяется якорь сноски. В мобильном интерфейсе Wikipedia (Minerva) стандартный переход к категории статьи недоступен. Поэтому при обнаружении Minerva в Chrome Mobile проверка перехода к категории условно пропускается. В настольных браузерах сценарий выполняется полностью.

## Mobile UI

Общие предусловия: загруженное устройство Android, установленное приложение `org.wikipedia`, завершённый onboarding с английским языком по умолчанию, готовый Appium Server и UiAutomator2. `MobileEnvironmentValidator` проверяет окружение перед набором. Для четырёх сценариев работы со статьёй начальное открытие выполняется через deep link: приложение сразу загружает нужную статью, что сокращает время подготовки. Сценарии поиска и истории открывают статьи через интерфейс приложения и проверяют соответствующие пользовательские действия.

### Поиск и открытие статей (MobileSearchTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldFindArticle` | smoke, regression | Открыть поиск, ввести Java или JavaScript (два запуска) | В результатах есть `Java (programming language)` или `JavaScript` |
| `shouldShowNoResults` | regression | Выполнить поиск `xyzqwerty987654` | Отображается состояние отсутствия результатов |
| `shouldClearQuery` | regression | Найти Java, убедиться в наличии статьи, очистить запрос | Предыдущий запрос и результат отсутствуют |
| `shouldOpenArticle` | smoke, regression | Найти Java и открыть соответствующий результат | Заголовок `Java (programming language)` |

### Работа со статьёй (MobileArticleTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldNavigateToSection` | regression | Открыть Java по deep link, выбрать History в оглавлении | Целевой заголовок раздела видим |
| `shouldSwitchArticleLanguage` | regression | Открыть Java по deep link, выбрать Russian | Заголовок русской статьи `Java` |
| `shouldFindTextInArticle` | regression | Открыть Java по deep link, найти текст `Java`, перейти к следующему совпадению | Более одного совпадения, корректный начальный индекс, неизменное общее число; индекс увеличивается циклически |
| `shouldSaveArticle` | regression | Открыть `Java version history` по deep link, удалить её из стандартного списка при наличии, сохранить, открыть Saved | Статья присутствует в Saved; после проверки статья повторно открывается и удаляется из стандартного списка |

### История и настройки (MobileNavigationTest)

| Метод | Группа | Предусловие и действия | Ожидаемый результат |
|---|---|---|---|
| `shouldOpenArticleFromHistory` | regression | Найти Java через поиск, открыть статью, вернуться на главный экран и выбрать её в истории | Повторно открыта статья `Java (programming language)` |
| `shouldOpenSettings` | smoke, regression | Вернуться на главный экран, открыть Settings | Заголовок Settings и наличие настройки Wikipedia languages |

## API

Общее предусловие: доступ к `https://en.wikipedia.org/`. `WikipediaApiClient` выполняет GET `/w/api.php` с `action=query`, `format=json`, `formatversion=2`, User-Agent проекта и тайм-аутами подключения и чтения 20 секунд по умолчанию. Для всех запросов проверяются HTTP 200, JSON и отсутствие ошибки API (`error` равен `null`).

### Проверки MediaWiki API (WikipediaApiTest)

| Метод | Группа | Действия | Ожидаемый результат |
|---|---|---|---|
| `shouldFindArticle` | smoke, regression | `list=search`, `srsearch=Java (programming language)`, `srnamespace=0`, `srlimit=20` | В заголовках результатов присутствует Java |
| `shouldRetrieveArticle` | smoke, regression | `titles=Java (programming language)`, `prop=info\|extracts`, `exintro=1`, `explaintext=1` | Одна страница, точный заголовок, namespace 0, положительный pageid, contentmodel wikitext, непустой extract и отсутствие missing |
| `shouldReportMissingArticle` | regression | Запросить `WikipediaUITestingNonexistent987654321` по `titles` | Одна запись с заданным заголовком, `missing=true`, pageid отсутствует |
| `shouldRetrieveRussianLanguageLink` | regression | `titles=Selenium (software)`, `prop=langlinks`, `lllang=ru` | Одна страница и одна русская ссылка с `lang=ru` и заголовком Selenium |
| `shouldRetrieveRevisionHistory` | regression | `titles=Java (programming language)`, `prop=revisions`, `rvprop=ids\|timestamp`, `rvlimit=5`, `rvdir=older` | Пять записей, положительные уникальные revid, временные метки отсортированы от новых к старым (с допустимыми совпадениями) |

## Управление данными и состоянием

| Компонент | Реализация |
|---|---|
| `WikipediaTestData` | Заголовки, URL, разделы, сноски, медиафайл и отрицательный поисковый запрос для Web UI и API |
| `MobileTestData` | Запросы Java и JavaScript, History, Russian, отдельная тестовая статья для проверки сохранения |
| `TestConfig` | Чтение properties, переопределение через JVM, проверка чисел, логических значений и HTTP URL |
| `@DataProvider` | Три точных заголовка в Web UI и два поисковых запроса в Android UI |

Web UI использует отдельный WebDriver на каждый метод. В `@AfterMethod` драйвер закрывается даже при ошибке. User-Agent определяется один раз на комбинацию браузера, headless и эмуляции в пределах JVM с помощью пробной сессии и сохраняется в кеше. Идентификатор `WikipediaUITestingBot/1.0 (educational testing; https://github.com/vkuryndin/WikipediaUITesting)` добавляется к исходному User-Agent. Chrome Mobile сохраняет мобильные параметры и Client Hints.

Mobile UI использует одну Appium-сессию на класс (три сессии для полного набора). Перед последующими методами выполняются `terminateApp` и `activateApp`; `noReset=true` сохраняет данные, язык и onboarding. Сессия закрывается в `@AfterClass`. История чтения сохраняется, тест истории самостоятельно открывает нужную статью перед проверкой. Перед проверкой сохранения статья Java version history удаляется из стандартного списка, если она уже присутствует. Тест сохраняет её, проверяет наличие в Saved и удаляет после успешной проверки. При повторном запуске та же подготовка восстанавливает нужное начальное состояние. Остальные данные приложения сохраняются.

## Стабильность и время выполнения тестов

- Page Objects используют явные ожидания видимости, кликабельности и состояния элементов; локаторы Android используют resource-id, текст и ограниченные XPath. По умолчанию Web UI ожидает до 20 секунд, Mobile UI — до 30 секунд.
- `BaseWebPage` вызывает `DonationBanner.suppress()` в общих ожиданиях. CSS ограничен известными fundraising-оверлеями на главной странице и страницах статей; правило действует и для позднего появления подходящего баннера в том же документе. Проверяемые действия выполняются средствами Selenium. Поведение баннеров исключено из функционального покрытия.
- Android `ArticlePage` обрабатывает известный диалог пожертвований при ожидании заголовка; `MainPage` обрабатывает предложение виджета поиска и отдельные диалоги. Заголовки и разделы учитывают особенности разметки Android.
- Два сценария поисковых подсказок используют однократный повтор получения списка при тайм-ауте: обновление главной страницы, повторный ввод запроса и явное ожидание до 20 секунд. Первоначальная ошибка и повторный шаг записываются в Allure. При распознанной странице HTTP 429 повтор запрещён.
- При распознавании страницы ошибки Wikimedia с HTTP 429 в завершении упавшего Web UI-теста `BaseWebTest` останавливает последующие сценарии в том же тестовом процессе, отмечая их как skipped. Такие пропуски свидетельствуют о неполной регрессии.
- Переиспользование Appium-сессии сокращает время её создания при выполнении нескольких методов. Deep Links ускоряют подготовку четырёх тестов работы со статьёй. Отключение анимаций и настройка UiAutomator2 `waitForIdleTimeout=2000` мс сокращают время ожидания интерфейса.
- Gradle повторно выполняет живые тесты даже при неизменных исходниках. В CI Web UI использует один fork; мобильные и API-задачи выполняются последовательно.

## Отчётность и диагностика

| Источник | Содержание |
|---|---|
| `build/reports/tests/{test,mobileTest,apiTest}/index.html` | HTML-отчёты Gradle по наборам |
| `build/test-results/` | Результаты TestNG в формате Gradle XML |
| `build/allure-results/` | Результаты и вложения Allure |
| `build/ui-diagnostics/<browser>-<mode>/` | HTML страницы, скриншот и URL при ошибке Web UI |
| `build/ui-diagnostics/android/` | XML интерфейса и скриншот при ошибке Android UI |
| Allure API attachments | HTTP-метод и URI, статус, тело ответа для выполненных запросов |

Шаги `WebTestSteps`, `MobileTestSteps` и API-клиента записываются в Allure. UI-диагностика создаётся при наличии активного драйвера и падении метода. При ошибке подготовки окружения следует анализировать консоль и CI-артефакты. Перед каждым отдельным вызовом тестовых задач Gradle удаляет предыдущие результаты Allure один раз; для единого локального отчёта используйте `test mobileTest apiTest --continue`.

В одном из локальных регрессионных запусков успешно выполнены все 33 сценария Web UI, Mobile UI и API. В полной регрессии ожидается 95 результатов: 95 passed либо 94 passed и штатный пропуск проверки категорий Chrome Mobile при успешном выполнении всех тестовых заданий. Бейдж Tests в README показывает фактические результаты последнего полного CI основной ветки. Результаты полной регрессии по окружениям доступны в [Allure Report](https://vkuryndin.github.io/WikipediaUITesting/) и [GitHub Actions](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml).

## Итоговое функциональное покрытие

| Область | Реализованное покрытие |
|---|---|
| Web UI | Главная страница, поиск, подсказки, языки, переходы, оглавление, сноски, обсуждение, версии, категории, изображения |
| Android UI | Поиск, открытие и чтение статьи, оглавление, языки, поиск текста, Saved, история, настройки |
| API | Поиск, получение содержимого, отсутствующая статья, языковые ссылки, история версий |
| Организация тестов | Page Object Model, шаги, фабрики, конфигурация, параметризация, smoke и regression |
| Окружения | Три настольных браузера, мобильная эмуляция, Android 16/17 и API |
| Диагностика | Скриншоты, HTML/XML, HTTP-вложения, проверки готовности, журналы CI |
| Автоматизация | Компиляция, PMD, CPD, OSV, полная регрессия и отдельные workflows, Allure |

Покрытие характеризует пользовательские сценарии и API-контракты Wikipedia.

[Вернуться к README](../README.md)
