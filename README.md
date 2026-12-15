# WikipediaUITesting

**Итоговый проект (сессионное задание). Тестирование сервисов и приложений**

Проект представляет собой набор автоматизированных тестов Wikipedia, разработанный в рамках учебного задания. Проверяются веб-интерфейс энциклопедии, официальное приложение Wikipedia для Android и MediaWiki Action API. Тесты выполняются локально и в GitHub Actions; результаты доступны в отчётах Gradle и Allure.

## Статус проекта

| Показатель | Значение |
|---|---|
| Java / Gradle | 17 / 9.8.0 |
| Сборка, PMD, CPD, OSV | [![General Build](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml) |
| Полная регрессия | [![Full CI](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml/badge.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml) |
| Тестирование | [![Tests](https://raw.githubusercontent.com/vkuryndin/WikipediaUITesting/badges/ci-badges/tests.svg)](https://vkuryndin.github.io/WikipediaUITesting/) |
| Уязвимости зависимостей | [![Vulnerabilities](https://raw.githubusercontent.com/vkuryndin/WikipediaUITesting/badges/ci-badges/vulnerabilities.svg)](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml) |
| Web UI / Mobile UI / API | 17 / 11 / 5 запусков на одном окружении каждого типа |
| Allure Report | [![Allure](https://img.shields.io/badge/Allure-Report-1676bc)](https://vkuryndin.github.io/WikipediaUITesting/) |

Статусы General Build и Full CI обновляются средствами GitHub Actions. Tests показывает количество пройденных и пропущенных тестов последней полной регрессии основной ветки, Vulnerabilities — количество совпадений OSV по проверенным версиям зависимостей. Числовые бейджи обновляются автоматически в служебной ветке `badges` после соответствующих запусков. Подробные результаты доступны в Job Summary, Allure и артефакте `build-quality`.

## Основные возможности

- Web UI: поиск статей, поисковые подсказки, проверка главной страницы, переходы между статьями, смена языка, оглавление, ссылки на источники, обсуждение, история изменений, категории и просмотр изображений.
- Android UI: поиск и открытие статей, оглавление, поиск текста внутри статьи, сохранённые статьи, смена языка, история чтения и настройки приложения.
- Параметризованные сценарии TestNG, группы `smoke` и `regression`, Page Object Model и явные ожидания элементов интерфейса.
- Воспроизводимый запуск через Gradle Wrapper и единый файл настроек.

## Дополнительные возможности

- Пять API-тестов на REST Assured с проверкой структуры и содержимого ответов MediaWiki.
- Кроссбраузерное тестирование в Chrome, Firefox, Edge и мобильной эмуляции Chrome; тестирование мобильного приложения на Android 16 и Android 17.
- Предварительная проверка Android-окружения, переиспользование Appium-сессии внутри класса и подготовка статьи по deep link для сценариев работы со статьёй.
- Централизованное исключение известных баннеров пожертвований из Web UI-сценариев, обработка отдельных диалогов Android и идентификация тестового клиента в User-Agent.
- Автоматическая компиляция, статический анализ PMD, поиск дублирования CPD и проверка разрешённых зависимостей через OSV.
- Allure с шагами, диагностическими вложениями, историей запусков, разделением по окружениям и публикацией на GitHub Pages.
- Отдельные ручные workflows для Chrome Mobile, Android 16, Android 17 и диагностики доступности Wikipedia.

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
    T[TestNG: тестовые сценарии] --> BW[BaseWebTest]
    T --> BM[BaseMobileTest]
    T --> A[WikipediaApiClient]
    BW --> WF[WebDriverFactory]
    BM --> MF[MobileDriverFactory]
    BW --> W[WebTestSteps]
    BM --> M[MobileTestSteps]
    W --> WP[Web Page Objects и компоненты]
    M --> MP[Android Page Objects]
    WF --> WD[WebDriver / Selenium]
    MF --> AD[AndroidDriver / Appium]
    WP --> WD
    MP --> AD
    A --> RA[REST Assured]
    WD --> WEB[Wikipedia Web]
    AD --> AND[Wikipedia Android]
    RA --> API[MediaWiki Action API]
    BW --> DIAG[Диагностика UI]
    BM --> DIAG
    BM --> ENV[MobileEnvironmentValidator]
    DIAG --> R[Allure: вложения]
    W --> R
    M --> R
    A --> R
```

Базовые тестовые классы создают драйверы через фабрики и передают их объектам шагов и страниц. `TestConfig` предоставляет настройки, `WikipediaTestData` и `MobileTestData` — тестовые данные. Gradle запускает наборы TestNG и формирует отчёты; GitHub Actions управляет окружениями и публикацией результатов. Инфраструктура запуска описана отдельно в [CI.md](docs/CI.md).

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

## Поддерживаемые тестовые окружения

| Окружение | Runner в CI | Тестовые сценарии |
|---|---|---:|
| Chrome | Ubuntu 24.04 | 17 |
| Firefox | Ubuntu 24.04 | 17 |
| Edge | Windows Server 2025 | 17 |
| Chrome Mobile (390 × 844, DPR 3) | Ubuntu 24.04 | 17 |
| Android 16 (API 36) | Ubuntu 24.04 | 11 |
| Android 17 (API 37 / SDK 37.0) | Ubuntu 24.04 | 11 |
| MediaWiki Action API | Ubuntu 24.04 | 5 |
| **Всего** | | **95** |

Локальная инструкция рассчитана на Windows 10 x64 и PowerShell. Состав набора: 30 методов TestNG, 33 выполнения с учётом параметризации при запуске одного веб-набора, одного мобильного набора и API-тестов. Полная регрессия в CI предусматривает 95 результатов.

В мобильном интерфейсе Wikipedia (Minerva) стандартный переход к категории статьи недоступен. Поэтому при обнаружении Minerva в Chrome Mobile проверка перехода к категории условно пропускается. В настольных браузерах сценарий выполняется полностью. Полная регрессия считается успешной при 95 passed либо 94 passed и одном штатном пропуске этого теста, если все задания тестирования завершились успешно. Условия итоговой проверки описаны в [CI.md](docs/CI.md).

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
| General Build | Push, Pull Request и ручной запуск; компиляция, PMD, CPD, OSV; публикация Vulnerabilities |
| Full CI with Allure reports | Ручная полная регрессия, проверка полноты результатов, публикация Allure и Tests |
| Chrome Mobile Tests | Ручной запуск только Web UI в мобильной эмуляции |
| Android 16 Tests | Ручной запуск Android 16 с подробной диагностикой подготовки и тестирования |
| Android 17 Tests | Ручной запуск Android 17 с подробной диагностикой подготовки и тестирования |
| Wikipedia Connectivity Diagnostics | Проверка HTTP-доступа к Wikipedia через curl, Firefox и Chrome |

Полная регрессия выполняется последовательно по группам Web UI → Android UI → API. Генерация отчёта, валидация результатов, публикация на GitHub Pages и обновление Tests выделены в отдельные задания. Allure публикуется и при ошибках тестов, если отчёт успешно сформирован. При повторном запуске упавших заданий GitHub Actions также повторяет зависимые задания. Подробности конфигурации, качества, безопасности, артефактов и диагностики приведены в [CI.md](docs/CI.md).

## Отчёты о тестировании

[Открыть Allure Report](https://vkuryndin.github.io/WikipediaUITesting/) — объединённый отчёт полной регрессии с результатами по окружениям, шагами тестовых сценариев, историей запусков, скриншотами и другими диагностическими вложениями.

[История запусков Full CI](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml) содержит журналы выполнения и артефакты каждого запуска. [CI.md](docs/CI.md) описывает формирование и публикацию отчёта.

## Проблемы и их решения

| Проблема | Решение в проекте |
|---|---|
| Ограничения HTTP 429 при обращении к Wikipedia из GitHub Actions | Идентификация автоматизированного клиента через User-Agent, последовательный запуск конфигураций и остановка дальнейших запросов при обнаружении ограничения |
| Нестабильное появление поисковых подсказок | Однократное обновление страницы и повторный ввод запроса при тайм-ауте ожидания списка; повтор фиксируется в Allure и исключается при распознанной странице HTTP 429 |
| Баннеры пожертвований перекрывают элементы интерфейса | Общая обработка известных веб-баннеров средствами CSS; обработка диалогов мобильного приложения средствами Appium |
| Различия настольного и мобильного интерфейсов Wikipedia | Адаптация локаторов и действий для Minerva, условный пропуск проверки категорий |
| Различия XML-разметки Android 16 и Android 17 | Локаторы, учитывающие доступные атрибуты элементов в обеих версиях Android |
| Аппаратное ускорение Android Emulator в окружении VMware Workstation | Выбор и ручная установка AEHD 2.2.0 для запуска эмулятора без включения Hyper-V и WHPX |
| Длительное выполнение мобильных тестов | Переиспользование Appium-сессий, перезапуск приложения между методами и открытие статьи по deep link при подготовке сценариев |
| Сбои при загрузке Android Emulator в CI | Общий скрипт подготовки и запуска эмулятора с журналами SDK, KVM, QEMU, ADB и Android |
| Сбои UiAutomator2 на Android 16 в CI | 4096 МБ памяти эмулятора, 60 секунд на установку серверного APK UiAutomator2 и сбор диагностических журналов |
| Длительная проверка исправлений при полной регрессии | Отдельные workflows для Chrome Mobile, Android 16, Android 17 и диагностики доступа к Wikipedia |
| Отчётность при ошибках тестов и неполной регрессии | Раздельные задания генерации Allure, проверки результатов и публикации отчёта |

## Документация

| Документ | Содержание |
|---|---|
| [SETUP.md](docs/SETUP.md) | Установка инструментов, настройка браузеров и Android, запуск и устранение проблем |
| [TESTING.md](docs/TESTING.md) | Все тестовые сценарии, данные, жизненный цикл, функциональное покрытие и диагностика |
| [CI.md](docs/CI.md) | Архитектура GitHub Actions, все workflows, контроль качества и отчётность |

