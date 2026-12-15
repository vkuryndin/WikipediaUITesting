# Непрерывная интеграция и регрессионное тестирование

GitHub Actions автоматизирует компиляцию, контроль качества и безопасности зависимостей, запуск тестов в семи окружениях, формирование отчётов и диагностику. Конфигурации находятся в `.github/workflows/`, команды и обработка результатов — в `.github/ci/`, параметры Allure — в `.github/allure/`.

## 1. Workflows

| Workflow | Файл | Триггер | Назначение |
|---|---|---|---|
| General Build | [`build.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/build.yml) | Push, Pull Request, вручную | Компиляция, PMD, CPD, OSV, тесты валидатора регрессии, бейдж Vulnerabilities |
| Full CI with Allure reports | [`ci.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/ci.yml) | Вручную | Полная регрессия, Allure, проверка регрессии, GitHub Pages, бейдж Tests |
| Chrome Mobile Tests | [`chrome-mobile.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/chrome-mobile.yml) | Вручную | Отдельный Web UI в мобильной эмуляции |
| Android 16 Tests | [`android-16.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-16.yml) | Вручную | Android 16 с расширенной диагностикой и мобильными тестами |
| Android 17 Tests | [`android-diagnostics.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-diagnostics.yml) | Вручную | Android 17 с расширенной диагностикой и мобильными тестами |
| Wikipedia Connectivity Diagnostics | [`diagnostics.yml`](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/diagnostics.yml) | Вручную | Проверка доступа к Wikipedia |

General Build выполняется независимо от тестовых workflows. Полная регрессия и четыре отдельных ручных workflow используют общую группу `wikipedia-full-regression` с `cancel-in-progress: false`. Это ограничивает одновременно выполняющиеся запуски, обращающиеся к Wikipedia. GitHub Actions допускает один активный и один ожидающий запуск в группе; новый ожидающий запуск может заменить предыдущий ожидающий.

## 2. Архитектура CI

### General Build

```mermaid
flowchart TD
    B0[Push / Pull Request / ручной запуск] --> B1[Java 17 и Gradle cache]
    B1 --> BT[Тесты валидатора регрессии]
    BT --> B2[Компиляция и разрешение зависимостей]
    B2 --> B3[Установка PMD]
    B3 --> B4[PMD и CPD]
    B2 --> B5[OSV — при успешной компиляции]
    B4 --> B6[Артефакт build-quality]
    B5 --> B6
    B6 --> BB[Publish vulnerabilities badge — основная ветка]
```

### Full CI with Allure reports

```mermaid
flowchart TD
    F0[Ручной запуск] --> W[Web UI: 4 окружения / 68 сценариев]
    W --> M[Android UI: 2 окружения / 22 сценария]
    M --> A[API: 5 сценариев]
    A --> R[Сбор результатов Web UI, Android UI и API]
    R --> V[Проверка состава и подсчёт результатов, флаг complete]
    V --> H[Восстановление истории Allure]
    H --> G[Генерация Allure и сохранение артефактов]
    G --> Q[Regression validation]
    G --> P[GitHub Pages — при готовом отчёте и основной ветке]
    G --> TB[Publish tests badge — основная ветка]
```

### Отдельные ручные workflows

#### [Chrome Mobile Tests](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/chrome-mobile.yml)

```mermaid
flowchart TD
    C[Chrome Mobile Tests] --> C1[Web UI: 17 сценариев]
    C1 --> C2[Результаты и диагностика Chrome Mobile]
```

#### [Android 16 Tests](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-16.yml)

```mermaid
flowchart TD
    N16[Android 16 Tests] --> N16A[SDK / KVM / AVD / Appium]
    N16A --> N16B[Mobile UI: 11 сценариев]
    N16B --> N16C[Результаты и диагностика Android 16]
```

#### [Android 17 Tests](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/android-diagnostics.yml)

```mermaid
flowchart TD
    N17[Android 17 Tests] --> N17A[SDK / KVM / AVD / Appium]
    N17A --> N17B[Mobile UI: 11 сценариев]
    N17B --> N17C[Результаты и диагностика Android 17]
```

#### [Wikipedia Connectivity Diagnostics](https://github.com/vkuryndin/WikipediaUITesting/actions/workflows/diagnostics.yml)

```mermaid
flowchart TD
    X[Wikipedia Connectivity Diagnostics] --> X1[curl / Firefox / Chrome последовательно]
    X1 --> X2[Артефакт wikipedia-diagnostics]
```

## 3. General Build

General Build запускается при каждом push в любую ветку, при Pull Request и вручную. При отправке нескольких коммитов одним push выполняется сборка конечного коммита. Runner `ubuntu-24.04`, JDK Temurin 17, ограничение времени основного задания 10 минут. Используются `actions/checkout@v6`, `actions/setup-java@v5`, `gradle/actions/setup-gradle@v5`, `actions/upload-artifact@v7`.

| Этап | Реализация | Результат |
|---|---|---|
| Test regression validation script | `python3 -m unittest discover -s .github/ci -p 'test_*.py' -v` | Модульные тесты валидатора результатов регрессии |
| Compile tests and resolve dependencies | `build.sh compile` | `compileTestJava`, `ciResolvedDependencies` |
| Install PMD | `build.sh install-pmd` | PMD 7.30.0 из официального релиза, добавление в PATH |
| PMD static analysis | `build.sh pmd` | Правила `rulesets/java/quickstart.xml`, classpath тестовых зависимостей, `pmd.txt` |
| CPD duplicate code detection | `build.sh cpd` | Java, минимум 100 токенов, `cpd.txt` |
| OSV dependency vulnerability scan | `check-dependencies.py` | `osv-report.json` и Job Summary |
| Upload quality reports | Артефакт `build-quality` | Каталог `build/ci-quality/`, хранение 14 дней |
| Publish vulnerabilities badge | Отдельное задание `badge`, `publish-badge.py vulnerabilities` | SVG в ветке `badges` для основной ветки, тайм-аут 5 минут |

Компиляция и разрешение зависимостей выполняются одной командой:

```bash
bash gradlew --no-daemon --init-script .github/ci/dependencies.init.gradle compileTestJava ciResolvedDependencies
```

`dependencies.init.gradle` регистрирует отдельную CI-задачу. Она разрешает `compileClasspath`, `runtimeClasspath`, `testCompileClasspath` и `testRuntimeClasspath`, проверяет отсутствие неразрешённых зависимостей, собирает уникальные Maven-координаты с фактическими версиями в `dependencies.json` и сохраняет `classpath.txt` для PMD. Gradle выбирает версии с учётом BOM и транзитивных зависимостей.

Python-скрипт отправляет запросы в OSV API `https://api.osv.dev/v1/querybatch` пакетами до 100 модулей, обрабатывает пагинацию и повторяет сетевые запросы при ошибках. Пустой список зависимостей считается ошибкой. Отчёт содержит количество проверенных модулей и список совпадений: координаты, версия, идентификатор уязвимости и ссылка. При обнаружении уязвимостей скрипт завершает работу кодом 1; ошибки получения данных также приводят к сбою проверки.

PMD и CPD проверяют `src`. Bash использует `pipefail`, поэтому ошибки инструментов сохраняются при записи вывода через `tee`. Установка PMD и сканирование OSV зависят от успешной компиляции; PMD и CPD запускаются при успешной установке PMD и отсутствии отмены workflow. CPD может выполняться после ошибки PMD. Артефакт качества загружается при любом статусе задания.

General Build выполняет модульные тесты валидатора регрессии, компиляцию проекта, статический анализ кода с помощью PMD и CPD, а также проверку безопасности прямых и транзитивных Maven-зависимостей с помощью OSV. Результаты проверок сохраняются в артефактах соответствующего запуска.

## 4. Full CI with Allure reports

### Конфигурации тестирования

| Группа | Окружение / параметры | Runner | Запуски | Тайм-аут job |
|---|---|---|---:|---:|
| Web UI | `chrome`, headless, desktop | Ubuntu 24.04 | 17 | 15 мин |
| Web UI | `firefox`, headless, desktop | Ubuntu 24.04 | 17 | 15 мин |
| Web UI | `edge`, headless, desktop | Windows Server 2025 | 17 | 15 мин |
| Web UI | `chrome-mobile`, headless, mobile emulation | Ubuntu 24.04 | 17 | 15 мин |
| Android UI | API 36, SDK `36`, Google Play x86_64 | Ubuntu 24.04 | 11 | 35 мин |
| Android UI | API 37, SDK `37.0`, Google Play x86_64 | Ubuntu 24.04 | 11 | 35 мин |
| API | REST Assured | Ubuntu 24.04 | 5 | 10 мин |
| **Всего** | | | **95** | |

Web и Android используют `strategy.fail-fast: false` и `max-parallel: 1`. В каждой группе одновременно выполняется одно задание; очередность конфигураций определяет GitHub Actions. Группа Android зависит от Web, API зависит от Android. Эти этапы используют `if: !cancelled()`, поэтому могут выполняться после ошибок предыдущих групп. Генерация отчёта зависит от всех трёх групп и также выполняется при отсутствии отмены. Тайм-ауты отдельных jobs ограничивают длительность зависаний. При Re-run failed jobs GitHub Actions повторяет также зависимые задания, включая успешно завершившиеся ранее Android и API при падении Web UI. Последовательность сохранена для ограничения нагрузки на Wikipedia.

### Web UI

Linux использует `web.sh`: вывод версии браузера, вызов Gradle с `web.headless=true`, `web.browser`, `web.mobile.emulation` и `webForks=1`. Браузеры предоставляются runner-образом. Windows использует `edge.ps1`, который записывает версии Edge и EdgeDriver и запускает `gradlew.bat` с соответствующими параметрами. Selenium Manager используется для управления драйверами. Конфигурация Java одинакова во всех тестовых задачах.

Chrome Mobile использует устройство с viewport 390 × 844, DPR 3, touch и мобильными Client Hints. Тесты используют общие Page Objects с учётом Minerva. В мобильном интерфейсе Wikipedia (Minerva) стандартный переход к категории статьи недоступен. Поэтому при обнаружении Minerva в Chrome Mobile проверка перехода к категории условно пропускается. В настольных браузерах сценарий выполняется полностью. В двух сценариях поисковых подсказок `HomePage.enterSearchQueryAndWaitForSuggestions()` выполняет одно повторное получение списка при тайм-ауте: обновляет страницу и вводит запрос снова. Первая ошибка и повтор фиксируются в Allure. При распознанной странице HTTP 429 повтор исключён; при втором тайм-ауте тест завершается ошибкой. Фабрика браузеров добавляет к исходному User-Agent идентификатор проекта. При распознавании HTTP 429 в завершении неуспешного сценария оставшиеся запросы в тестовом процессе прекращаются.

### Android UI

Обе версии Android используют **один и тот же** `android-diagnostics.sh`. Значение `SDK_API` определяется конфигурацией окружения. Android Emulator запускается непосредственно из Bash.

| Стадия | Действия |
|---|---|
| Inspect runner resources | CPU, память, диск, `/dev/kvm` |
| Enable KVM | Правила udev, права на KVM, проверка чтения и записи |
| Install Linux emulator dependencies | Системные библиотеки QEMU, графики и звука, curl и jq через apt |
| Update Android SDK command-line tools | Временная копия SDK Manager, установка `cmdline-tools;latest` со стабильного канала |
| Install emulator and image | Лицензии, `platform-tools`, `emulator`, `platforms;android-<SDK_API>`, Google Play x86_64 |
| Check shared libraries | `ldd` для QEMU с библиотеками эмулятора, ошибка при `not found` |
| Check acceleration | Версии инструментов и `emulator -accel-check` |
| Create AVD | `wiki-api36-ci` или `wiki-api37-ci`, запись списка AVD и config.ini при наличии |
| Launch emulator | Порт 5554, два CPU, `-accel on`, `-gpu software`, `-no-window`, `-no-snapshot`, `-noaudio`, `-no-boot-anim`, `-verbose`, `-show-kernel` |
| Wait for boot | Проверка процесса, состояния ADB, `sys.boot_completed=1` и готовности package manager; лимит ожидания 600 секунд |
| Verify version | Сверка фактического API, пробуждение, снятие блокировки, отключение анимаций |
| Install Appium and download APK | Appium 4.1.0, UiAutomator2 10.8.6, официальный Wikipedia APK `50624-r-2026-12-11` |
| Run Android UI tests | `mobile.sh`: установка APK, onboarding, запуск Appium и Gradle `mobileTest` |
| Cleanup | Диагностика, завершение эмулятора и logcat, сохранение статуса и кода возврата |

Для API 36 эмулятор получает `-memory 4096`, Appium — `uiautomator2ServerInstallTimeout=60000` мс. Для API 37 сохраняются штатные параметры памяти и времени установки.

Системные образы имеют идентификаторы `system-images;android-36;google_apis_playstore;x86_64` и `system-images;android-37.0;google_apis_playstore;x86_64`. SDK 37.0 соответствует целевому API 37; скрипт проверяет `ro.build.version.sdk` после загрузки.

`mobile.sh` устанавливает APK с выдачей runtime permissions (`adb install -g`), запускает приложение и завершает onboarding через интерфейс на основании XML-разметки и доступных кнопок. Готовность определяется по `main_nav_bar`. Максимальное окно ожидания onboarding — 180 секунд. Затем запускается Appium на `127.0.0.1:4723`; скрипт опрашивает `/status` до готовности (до 60 попыток с интервалом 2 секунды и сетевым тайм-аутом). Gradle получает путь ADB, UDID и имя устройства, `waitForIdleTimeout=2000` мс. Java preflight выполняет дополнительную проверку окружения до создания сессий. `mobile.sh` сохраняет финальный скриншот и logcat и завершает Appium при выходе.

### API

Вызов `bash gradlew --no-daemon apiTest` выполняет пять проверок MediaWiki Action API. HTTP-вложения включаются в Allure через API-клиент.

### Статусы и артефакты

В каждом тестовом задании Full CI шаг `report.sh status` сохраняет текущий `job.status` в `build/ci-diagnostics/status.txt`. Загрузка результатов выполняется с `always()`. Артефакты называются `results-chrome`, `results-firefox`, `results-edge`, `results-chrome-mobile`, `results-android-36`, `results-android-37`, `results-api`. Срок хранения — 14 дней. При наличии сохраняются Allure results, HTML/XML-отчёты Gradle и диагностические каталоги соответствующего окружения.

## 5. Allure, проверка регрессии и публикация

### Allure report generation

Задание `report` получает `results-*` через `actions/download-artifact@v7` в `ci-artifacts/`. Скрипт `prepare-results.py` выполняет следующие операции:

1. Проверяет наличие артефактов семи окружений и их `status.txt`.
2. Копирует `allure-results` в `ci-results/<environment>`.
3. Добавляет или заменяет метку `ciEnvironment` каждого `*-result.json`.
4. Сопоставляет состав результатов каждого окружения с `.github/ci/expected-results.json` по полному имени теста и значениям параметров, выявляет отсутствующие, неожиданные и повторные результаты. Ожидаемое количество вычисляется из этого же файла. Подсчитывает фактические и успешные результаты, допустимые и общие пропуски по окружениям; записывает таблицу и выявленные расхождения в Job Summary и выходные значения `complete`, `passed`, `expected`, `skipped`.
5. При полном отсутствии результатов останавливает формирование нового отчёта, сохраняя предыдущую опубликованную версию.

`report.sh history` использует GitHub CLI и jq для поиска последнего непросроченного артефакта `allure-history` той же ветки, исключая текущий запуск. При наличии восстанавливается `ci-history/history.jsonl`. Затем `report.sh generate` устанавливает Allure CLI 3.34.1 и выполняет:

```bash
allure generate --config .github/allure/allurerc.mjs ci-results/*
```

Конфигурация отчёта `.github/allure/allurerc.mjs` определяет семь окружений через `ciEnvironment`, имя отчёта, путь истории, `appendHistory: true` и переменные ветки, commit SHA и номера запуска. Скрипт проверяет непустую историю и наличие `index.html` в корне `allure-report` или `allure-report/awesome`. Путь с готовым отчётом передаётся следующим шагам.

### Regression validation

Отдельное задание `regression-status` зависит от `report` и проверяет флаг `complete`. Для каждого окружения требуются точное соответствие состава и количества результатов файлу `.github/ci/expected-results.json`, успешное завершение тестового задания и допустимые статусы тестов. При изменении состава сценариев или параметров DataProvider необходимо актуализировать этот файл. Полная регрессия допускает 95 passed или 94 passed и один штатный skipped для `ArticleNavigationTest.shouldNavigateToArticleCategory` в Chrome Mobile с причиной `Category navigation is unavailable in standard mobile view`. Остальные пропуски (включая HTTP 429), ошибки, недостающие, неожиданные и дублирующиеся результаты приводят к `complete=false`. При `complete != true` проверка завершает работу с ошибкой. Allure формируется и публикуется по общим правилам.

### Publish Allure to GitHub Pages

`report` формирует Pages-артефакт через `actions/upload-pages-artifact@v4` только в default branch. Имя артефакта включает номер попытки запуска (`github-pages-${{ github.run_attempt }}`) и передаётся заданию `pages` через выходной параметр `report`. При повторном запуске только публикации используется артефакт ранее выполненного задания `report`. Задание `pages` запускается после успешного `report` в default branch и использует `actions/deploy-pages@v4`. В настройках репозитория для Pages требуется источник GitHub Actions и доступ к окружению `github-pages`. Адрес отчёта: [WikipediaUITesting Allure Report](https://vkuryndin.github.io/WikipediaUITesting/).

Regression validation и публикация зависят от report независимо друг от друга. Успешная генерация отчёта с ошибками тестов позволяет опубликовать его; общий результат CI остаётся неуспешным при падении тестового задания или валидации. Отчётность позволяет анализировать и частичный прогон.

| Артефакт | Содержание | Хранение |
|---|---|---|
| `allure-report` | Готовый HTML-отчёт | 30 дней |
| `allure-history` | `history.jsonl` для следующих запусков | 90 дней |
| `github-pages-<номер попытки>` | Пакет публикации Pages в default branch | По настройкам Pages action |

### Публикация бейджей

Числовые бейджи Tests и Vulnerabilities публикуются отдельными заданиями `badge` в Full CI и General Build. Общий скрипт `publish-badge.py` формирует SVG на основании выходных значений `prepare-results.py` и `check-dependencies.py` соответственно. Публикация выполняется для основной ветки при отсутствии отмены; для General Build запуски Pull Request исключены. Бейджи обновляются также при ошибках тестирования и обнаружении уязвимостей OSV.

| Бейдж | Значение | Цвет |
|---|---|---|
| Tests | 95/95 passed либо 94/95 passed, 1 skipped при успешной валидации | Зелёный |
| Tests | Фактическое количество passed и skipped с пометкой incomplete при неполной регрессии | Красный |
| Vulnerabilities | 0 совпадений OSV | Зелёный |
| Vulnerabilities | Количество совпадений OSV больше нуля | Красный |
| Tests / Vulnerabilities | unavailable при отсутствии исходных числовых данных | Серый |

Скрипт автоматически создаёт ветку `badges` на основе commit SHA текущего запуска при первом обновлении. SVG хранятся в `ci-badges/tests.svg` и `ci-badges/vulnerabilities.svg`. В README используются прямые ссылки на эти файлы. Публикация использует GitHub REST API и временный `github.token` с разрешением `contents: write`. При конфликте записи предусмотрены ограниченные повторные попытки, а номер запуска и номер попытки защищают от перезаписи более свежего результата старым запуском. Ветка `badges` служебная; отчёты Allure публикуются отдельно на GitHub Pages.

```mermaid
flowchart TD
    B[General Build: OSV findings] --> VB[Publish vulnerabilities badge]
    C[Full CI: regression statistics] --> TB[Publish tests badge]
    VB --> V[badges / ci-badges / vulnerabilities.svg]
    TB --> T[badges / ci-badges / tests.svg]
    V --> R[README]
    T --> R
    C --> A[Allure report]
    A --> P[GitHub Pages]
    P --> R
```

## 6. Отдельные workflows для диагностики

В процессе разработки возникли проблемы с доступом к Wikipedia из GitHub Actions, выполнением тестов в Chrome Mobile, загрузкой Android 17 и стабильностью UiAutomator2 на Android 16. Для воспроизведения ошибок и проверки исправлений были добавлены отдельные workflows. Они позволяют проверять проблемные окружения и собирать диагностические данные без полной регрессии.

### Chrome Mobile Tests

Ручной запуск: **Actions → Chrome Mobile Tests → Run workflow**. Runner Ubuntu 24.04, Java 17, тайм-аут job 15 минут. Вызывается тот же `web.sh` с `BROWSER=chrome`, `EMULATION=true`. Выполняются 17 запусков Web UI; пропуск категории возможен при Minerva. Статус и диагностические материалы сохраняются в `results-chrome-mobile` на 14 дней.

### Android 16 Tests

Ручной запуск: **Actions → Android 16 Tests → Run workflow**. Runner Ubuntu 24.04, Java 17, Node.js 24, тайм-аут job 35 минут. Вызывается `android-diagnostics.sh` с `SDK_API=36`; выполняются 11 мобильных тестов. Результаты и логи сохраняются в `android-36-diagnostics` на 14 дней. Параметры эмулятора и Appium совпадают с конфигурацией API 36 полной регрессии.

### Android 17 Tests

Ручной запуск: **Actions → Android 17 Tests → Run workflow**. Runner Ubuntu 24.04, Java 17, Node.js 24, тайм-аут job 35 минут. Вызывается `android-diagnostics.sh` с `SDK_API=37.0`; при успешной подготовке выполняются 11 мобильных тестов. Результаты и логи сохраняются в `android-37-diagnostics` на 14 дней. Используется тот же путь подготовки окружения, что и в полной регрессии.

### Wikipedia Connectivity Diagnostics

Ручной запуск: **Actions → Wikipedia Connectivity Diagnostics → Run workflow**. Runner Ubuntu 24.04, Python 3.12, Selenium 4.55.0 и websocket-client 1.9.2. Тайм-аут job 10 минут. `diagnose-wikipedia.py` проверяет страницу Selenium последовательно через curl, Firefox и Chrome с идентифицирующим User-Agent. Для браузеров используется WebDriver BiDi: сохраняются HTTP-ответы и заголовки, итоговый URL, заголовок страницы, HTML и скриншот. Успешный браузерный запрос требует HTTP 200, заголовка статьи и успешной загрузки без ограничения доступа. При HTTP 429/503 или другой неуспешной проверке диагностика завершается после текущей проверки. Между успешными проверками выдерживается пауза 5 секунд. Артефакт `wikipedia-diagnostics` хранится 14 дней; в нём доступны `environment.json`, `summary.json`, HTTP-данные и материалы браузерных проверок.

Chrome Mobile Tests, Android 16 Tests и Android 17 Tests используют общий с Full CI тестовый код, конфигурацию и скрипты запуска. Connectivity Diagnostics выполняет самостоятельные проверки доступности Wikipedia. Результаты и диагностические материалы каждого workflow сохраняются в собственных артефактах. Формирование объединённого Allure-отчёта, итоговая проверка регрессии и публикация на GitHub Pages выполняются в рамках Full CI.

## 7. Диагностика мобильного тестирования

Для диагностики проблем с запуском эмуляторов и выполнением мобильных тестов реализован общий механизм сбора журналов и сведений о состоянии окружения. Он используется в полной регрессии на Android 16 и Android 17, а также при отдельных запусках Android 16 Tests и Android 17 Tests.

`android-diagnostics.sh` записывает название каждой стадии в `stages.log`. При штатном выходе и обрабатываемых ошибках сохраняется итоговый `diagnostic-status.txt`; при ошибке последние 60 строк `emulator.log` выводятся в консоль, если журнал существует. В Job Summary указываются статус, стадия и код возврата. Доступность отдельных файлов зависит от того, до какого этапа дошла подготовка устройства.

| Файл в `build/ci-diagnostics/` | Содержание |
|---|---|
| `stages.log`, `diagnostic-status.txt` | Хронология, последняя стадия, PASS/FAIL, код завершения |
| `runner.txt`, `kvm-setup.log` | Ресурсы runner и настройка KVM |
| `linux-dependencies.log`, `emulator-libraries.txt` | Установка и разрешение системных библиотек QEMU |
| `sdk-setup.log`, `sdk-licenses.log`, `sdk-install.log` | Обновление SDK, лицензии, установка образа |
| `versions.txt`, `android-version.txt` | Версии SDK Manager, Emulator, ADB, проверка ускорения и фактический API |
| `avd-create.log`, `avd-list.txt`, `avd-config.ini` | Создание и конфигурация AVD |
| `adb-server.log`, `boot-progress.log`, `emulator.log` | Запуск ADB, ход загрузки, QEMU и ядро Android |
| `boot-logcat.txt`, `logcat-final.txt`, `device-properties.txt`, `adb-final.txt` | Системные журналы и состояние устройства при доступном ADB |
| `boot-screen.png`, `emulator-process.txt`, `emulator-stop.txt` | Экран при завершении, состояние процесса и остановка |
| `appium-install.log`, `onboarding.xml`, `appium.log`, `mobile-tests.log` | Установка инструментов, начальный экран приложения, Appium и тесты |
| `final-screen.png`, `logcat.txt` | Финальное состояние после `mobile.sh` |
| `guest-memory.txt` | Сведения о памяти Android 16 |
| `android-crashes.txt`, `uiautomator2-exit-info.txt` | Журнал аварий Android и сведения о завершении процесса UiAutomator2 при ошибке `mobile.sh` |

При загрузке `boot-progress.log` содержит истекшее время, состояние ADB и `sys.boot_completed`; цикл ожидает 10 секунд между итерациями с дополнительным временем на команды ADB. Потоковый logcat запускается после появления доступного устройства. При завершении процесса эмулятора до загрузки скрипт фиксирует это как ошибку. При полном тайм-ауте job или принудительной отмене runner может остановить скрипт до выполнения завершающих действий или загрузки артефактов.

| Симптом | С чего начать |
|---|---|
| SDK Manager не найден или не устанавливает образ | `sdk-setup.log`, `sdk-install.log`, идентификатор SDK |
| QEMU не запускается | `emulator-libraries.txt`, `emulator.log`, `versions.txt` |
| Boot timeout | `diagnostic-status.txt`, `boot-progress.log`, `emulator.log`, logcat при наличии |
| Onboarding завис | `onboarding.xml`, `mobile-tests.log`, `final-screen.png` |
| Appium не готов | `appium.log`, `mobile-tests.log` |
| Падение UI-сценария | Gradle XML/HTML, Allure, `build/ui-diagnostics/` |
| HTTP 429 / 503 | Connectivity Diagnostics, HTTP-ответы и скриншоты |
| Ошибка Allure или неполная регрессия | Job Summary `report`, отдельное задание Regression validation, статусы и наличие артефактов |

## 8. Скрипты и права доступа

| Файл в `.github/ci/` | Назначение |
|---|---|
| `build.sh` | Компиляция, установка PMD, PMD/CPD |
| `dependencies.init.gradle` | Разрешение Maven-модулей и classpath |
| `check-dependencies.py` | Сканирование OSV |
| `web.sh`, `edge.ps1` | Запуск веб-тестов и запись версий браузеров |
| `android-setup.sh` | KVM, системные библиотеки, SDK Manager, Appium и APK |
| `android-diagnostics.sh` | Полный жизненный цикл эмулятора и диагностика |
| `mobile.sh` | APK, onboarding, Appium, тесты Android |
| `diagnose-wikipedia.py` | Сетевые и браузерные проверки |
| `prepare-results.py` | Объединение, маркировка и проверка результатов |
| `report.sh` | Статусы, история и формирование Allure |
| `publish-badge.py` | Формирование и публикация числовых SVG-бейджей |

Workflows используют `contents: read` и checkout с `persist-credentials: false`. Для загрузки истории report получает `actions: read` и временный `github.token`. Pages deployment получает `pages: write` и `id-token: write`. Задания публикации бейджей получают `contents: write`. Для публикации используется временный токен GitHub Actions. Правила репозитория должны разрешать создание и обновление служебной ветки `badges` этим токеном. Gradle cache ускоряет получение зависимостей в Build, Full CI и отдельных тестовых workflows.

## 9. Результаты проверок

Подробные результаты тестирования доступны в [Allure](https://vkuryndin.github.io/WikipediaUITesting/) и Job Summary соответствующего запуска. Отчёты статического анализа кода (PMD и CPD) и проверки безопасности зависимостей (OSV) сохраняются в артефакте `build-quality`; результаты OSV также выводятся в Job Summary.

[Вернуться к README](../README.md) · [Настройка окружения](SETUP.md) · [Описание тестов](TESTING.md)
