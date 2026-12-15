# WikipediaUITesting

**Итоговый проект (сессионное задание). Тестирование сервисов и приложений**

Проект представляет собой набор автоматизированных тестов Wikipedia, разработанный в рамках учебного задания. Проверяются веб-интерфейс энциклопедии, официальное приложение Wikipedia для Android и MediaWiki Action API. Тесты выполняются локально и в GitHub Actions; результаты доступны в отчётах Gradle и Allure.

## Статус проекта

| Показатель | Значение |
|---|---|
| Версия проекта | `1.0.0-SNAPSHOT` |
| Java / Gradle | 17 / 9.8.0 |
| Сборка, PMD, CPD, OSV | [![General Build](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml) |
| Полная регрессия | [![Full CI](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml) |
| Chrome Mobile | [![Chrome Mobile Tests](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/chrome-mobile.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/chrome-mobile.yml) |
| Android 17 | [![Android 17 Tests](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-diagnostics.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-diagnostics.yml) |
| Доступность Wikipedia | [![Connectivity Diagnostics](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/diagnostics.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/diagnostics.yml) |
| Web UI / Mobile UI / API | 17 / 11 / 5 запусков на одном окружении каждого типа |
| Allure Report | [Отчёт GitHub Pages](https://vkuryndin.github.io/WikipediaUITesting/) · [Запуски CI](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml) |

Статусы workflows обновляются средствами GitHub Actions. Числовые результаты тестирования публикуются в Job Summary и Allure, результаты PMD, CPD и OSV — в артефакте `build-quality` соответствующего запуска. Количество сценариев в таблице отражает состав набора.

## Основные возможности

- Web UI: поиск статей, поисковые подсказки, проверка главной страницы, переходы между статьями, смена языка, оглавление, ссылки на источники, обсуждение, история изменений, категории и просмотр изображений.
- Android UI: поиск и открытие статей, оглавление, поиск текста внутри статьи, сохранённые статьи, смена языка, история чтения и настройки приложения.
- Параметризованные сценарии TestNG, группы `smoke` и `regression`, Page Object Model и явные ожидания элементов интерфейса.
- Воспроизводимый запуск через Gradle Wrapper и единый файл настроек.

## Дополнительные возможности

- Пять API-тестов на REST Assured с проверкой структуры и содержимого ответов MediaWiki.
- Кроссбраузерное тестирование в Chrome, Firefox, Edge и мобильной эмуляции Chrome; матрица Android 16 и Android 17.
- Предварительная проверка Android-окружения, переиспользование Appium-сессии внутри класса и подготовка статьи по deep link для сценариев работы со статьёй.
- Централизованное исключение известных баннеров пожертвований из Web UI-сценариев, обработка отдельных диалогов Android и идентификация тестового клиента в User-Agent.
- Автоматическая компиляция, статический анализ PMD, поиск дублирования CPD и проверка разрешённых зависимостей через OSV.
- Allure с шагами, диагностическими вложениями, историей запусков, разделением по окружениям и публикацией на GitHub Pages.
- Отдельные ручные workflows для Chrome Mobile, Android 17 и диагностики доступности Wikipedia.

## Технологический стек

| Технология | Версия / назначение |
|---|---|
| Java | 17 |
| Gradle Wrapper | 9.8.0, Kotlin DSL |
| TestNG | 7.12.0 |
| Selenium Java / BOM | 4.55.0 |
| Appium Java Client | 11.1.0 |
| Appium Server / UiAutomator2 | 4.1.0 / 10.8.6 |
| REST Assured / json-path-gpath | 7.0.0 |
| Allure TestNG / Allure CLI | 3.2.0 / 3.34.1 |
| Node.js | 24 в CI |
| PMD / CPD | 7.30.0 |
| OSV | API проверки Maven-зависимостей |
| GitHub Actions | GitHub-hosted runners |

## Архитектура

```mermaid
flowchart TD
    T[TestNG: тестовые сценарии] --> W[WebTestSteps]
    T --> M[MobileTestSteps]
    T --> A[WikipediaApiClient]
    W --> WP[Web Page Objects и компоненты]
    M --> MP[Android Page Objects]
    F[Фабрики WebDriver и AndroidDriver] --> WP
    F --> MP
    C[TestConfig] --> F
    C --> WP
    C --> MP
    C --> A
    D[Тестовые данные] --> T
    WP --> S[Selenium / браузер]
    MP --> AP[Appium / UiAutomator2]
    S --> WEB[Wikipedia Web]
    AP --> AND[Wikipedia Android]
    A --> API[MediaWiki Action API]
    T --> R[Allure и Gradle]
    A --> R
```

Все тестовые классы размещены в `src/test/java/org/wikipedia/testing`.

| Пакет | Назначение |
|---|---|
| `tests.web`, `tests.mobile`, `tests.api` | Сценарии, assertions и жизненный цикл тестов |
| `pages.web`, `pages.web.components`, `pages.mobile` | Локаторы, операции с интерфейсом, явные ожидания |
| `steps` | Переиспользуемые последовательности действий и шаги Allure |
| `drivers` | Создание и настройка браузерных и Appium-сессий |
| `api` | HTTP-клиент MediaWiki |
| `config`, `data` | Настройки и тестовые данные |
| `utils` | Проверка Android-окружения, диагностические файлы и вложения Allure |
| `src/test/resources` | `config.properties` |
| `.github/workflows`, `.github/ci`, `.github/allure` | Workflows, сценарии автоматизации и настройка отчёта |

Page Object Model отделяет работу с интерфейсом от проверок бизнес-сценариев. Общие операции вынесены в базовые классы страниц и компоненты. Фабрики создают драйверы на основании конфигурации; TestNG управляет подготовкой и завершением сессий. Тестовые данные централизованы, параметры окружения можно переопределять системными свойствами JVM.

## Окружения и состав регрессии

| Окружение | Runner в CI | Запуски |
|---|---|---:|
| Chrome | Ubuntu 24.04 | 17 |
| Firefox | Ubuntu 24.04 | 17 |
| Edge | Windows Server 2025 | 17 |
| Chrome Mobile (390 × 844, DPR 3) | Ubuntu 24.04 | 17 |
| Android 16 (API 36) | Ubuntu 24.04 | 11 |
| Android 17 (API 37 / SDK 37.0) | Ubuntu 24.04 | 11 |
| MediaWiki Action API | Ubuntu 24.04 | 5 |
| **Всего** | | **95** |

Локальная инструкция рассчитана на Windows 10 x64 и PowerShell. Для Chrome Mobile предусмотрен условный пропуск проверки категории при интерфейсе Minerva. Состав набора: 30 методов TestNG, 33 запуска при выполнении одного веб-, одного мобильного и API-набора; полная матрица включает 95 запусков. Условия проверки результата матрицы описаны в [CI.md](docs/CI.md).

## Запуск тестов

Подготовьте окружение по [SETUP.md](docs/SETUP.md). Для Mobile UI требуется запущенный Android Emulator с установленной Wikipedia и Appium Server.

```powershell
.\gradlew.bat test
.\gradlew.bat mobileTest
.\gradlew.bat apiTest
```

Полный локальный набор с продолжением выполнения после ошибок отдельных задач:

```powershell
.\gradlew.bat test mobileTest apiTest --continue
```

Отдельные окружения и группы:

```powershell
.\gradlew.bat test "-Dweb.browser=firefox"
.\gradlew.bat test "-Dweb.browser=edge"
.\gradlew.bat test "-Dweb.mobile.emulation=true"
.\gradlew.bat test "-PtestGroup=smoke"
```

Отчёты Gradle доступны в `build/reports/tests/`, результаты Allure — в `build/allure-results/`. Для формирования общего локального отчёта выполните все нужные тестовые задачи одним вызовом Gradle, затем:

```powershell
allure generate build/allure-results
allure open
```

## Build и CI

| Workflow | Назначение |
|---|---|
| General Build | Push, Pull Request и ручной запуск; компиляция, PMD, CPD, OSV |
| Full CI with Allure reports | Ручная полная регрессия, проверка полноты результатов и публикация Allure |
| Chrome Mobile Tests | Ручной запуск только Web UI в мобильной эмуляции |
| Android 17 Tests | Ручной запуск Android 17 с подробной диагностикой подготовки и тестирования |
| Wikipedia Connectivity Diagnostics | Проверка HTTP-доступа к Wikipedia через curl, Firefox и Chrome |

Полная регрессия выполняется последовательно по группам Web UI → Android UI → API. Генерация отчёта, валидация результатов и публикация на GitHub Pages выделены в отдельные задания. Подробности конфигурации, качества, безопасности, артефактов и диагностики приведены в [CI.md](docs/CI.md).

## Документация

| Документ | Содержание |
|---|---|
| [SETUP.md](docs/SETUP.md) | Установка инструментов, настройка браузеров и Android, запуск и устранение проблем |
| [TESTING.md](docs/TESTING.md) | Все тестовые сценарии, данные, жизненный цикл, функциональное покрытие и диагностика |
| [CI.md](docs/CI.md) | Архитектура GitHub Actions, все workflows, контроль качества и отчётность |

