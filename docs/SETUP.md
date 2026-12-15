# Настройка окружения на Windows

Инструкция описывает установку и запуск веб-, мобильных и API-тестов WikipediaUITesting в Windows 10 x64. Все команды выполняются в PowerShell.

## 1. Программное обеспечение

Установите следующие компоненты:

| Компонент | Проверенная версия | Источник |
|---|---|---|
| JDK (Eclipse Temurin) | 17.0.21.1 | [Adoptium](https://adoptium.net/) |
| IntelliJ IDEA | — | [JetBrains](https://www.jetbrains.com/idea/download/) |
| Git | — | [Git for Windows](https://git-scm.com/download/win) |
| Google Chrome, Microsoft Edge, Mozilla Firefox | — | Официальные сайты браузеров |
| Node.js / npm | 24.15.0 / 11.12.1 | [Node.js](https://nodejs.org/) |
| Android Studio | Rabbit 3 (2026.2.3) | [Android Developers](https://developer.android.com/studio) |
| Appium Server | 4.1.0 | npm |
| UiAutomator2 | 10.8.6 | Appium CLI |
| Appium Inspector (для исследования интерфейса) | 2026.12.1 | [GitHub Releases](https://github.com/appium/appium-inspector/releases) |

Gradle 9.8.0 поставляется через Gradle Wrapper проекта. Драйверы браузеров загружаются автоматически через Selenium Manager.

Проверьте доступность Java, Git и Node.js в PowerShell. Переменная `JAVA_HOME` должна указывать на каталог установленного JDK 17. При необходимости задайте её в текущем сеансе PowerShell: `$env:JAVA_HOME = Read-Host "JDK location"` (путь к каталогу JDK) и `$env:Path = "$env:JAVA_HOME\bin;$env:Path"`.

В терминале проверьте версии:

```powershell
java -version
javac -version
git --version
node --version
npm --version
```

## 2. Подготовка проекта

Клонируйте репозиторий WikipediaUITesting с GitHub и откройте его в IntelliJ IDEA как Gradle-проект.

В настройках IDE выберите JDK 17 в качестве Project SDK и Gradle JVM. Для Gradle используйте Wrapper из репозитория.

В терминале IDE из корня проекта выполните:

```powershell
.\gradlew.bat --version
.\gradlew.bat compileTestJava
```

Gradle загрузит зависимости, указанные в `build.gradle.kts`, и скомпилирует тесты.

## 3. Запуск веб-тестов

Браузер по умолчанию — Chrome. Запуск с настройками из `src/test/resources/config.properties`:

```powershell
.\gradlew.bat test
```

Запуск в других браузерах:

```powershell
.\gradlew.bat test "-Dweb.browser=edge"
.\gradlew.bat test "-Dweb.browser=firefox"
```

Chrome в режиме эмуляции мобильного браузера:

```powershell
.\gradlew.bat test "-Dweb.browser=chrome" "-Dweb.mobile.emulation=true"
```

Запуск Chrome без отображения окна браузера:

```powershell
.\gradlew.bat test "-Dweb.browser=chrome" "-Dweb.headless=true"
```

HTML-отчёт: `build/reports/tests/test/index.html`. Для веб-тестов достаточно JDK, Gradle и выбранного браузера.

## 4. Установка Android SDK

Установите Android Studio. Откройте **Tools → SDK Manager**. Запомните путь к Android SDK, указанный в поле **Android SDK Location**.

На вкладке **SDK Platforms** установите Android 17 (API 37). На вкладке **SDK Tools** установите:

- Android SDK Platform-Tools;
- Android SDK Build-Tools;
- Android SDK Command-line Tools;
- Android Emulator.

В проверенном окружении используются Android Emulator 37.3.10.0 и ADB 37.0.3.

В PowerShell задайте переменную `ANDROID_HOME` для текущего сеанса. Введите путь из поля Android SDK Location:

```powershell
$env:ANDROID_HOME = Read-Host "Android SDK Location"
$env:Path = "$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\emulator;$env:Path"
adb version
emulator -version
```

Повторяйте настройку переменных в новых окнах PowerShell, из которых запускаются Appium, эмулятор или мобильные тесты. Изменять системные настройки Windows для этого не требуется.

## 5. Аппаратное ускорение эмулятора

Для запуска Android Emulator требуется аппаратная виртуализация Intel VT-x или AMD-V. Её состояние можно проверить в диспетчере задач Windows на вкладке «Производительность → ЦП».

Проверьте доступность гипервизора:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -accel-check
```

При использовании VMware Workstation запуск эмулятора проверен с Android Emulator Hypervisor Driver (AEHD) 2.2. Установка AEHD устраняет ошибку о неподдерживаемом Intel HAXM в проверенной конфигурации.

Порядок установки AEHD при необходимости:

1. Скачайте архив версии 2.2 с [официальной страницы релизов AEHD](https://github.com/google/android-emulator-hypervisor-driver/releases).
2. Распакуйте архив в отдельный каталог.
3. Откройте PowerShell от имени администратора и перейдите в каталог с `silent_install.bat`.
4. Выполните:

```powershell
.\silent_install.bat
```

Повторите проверку:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -accel-check
```

Пример успешной проверки:

```text
accel:
0
AEHD (version 2.2) is installed and usable.
accel
```

Для Windows с уже работающим WHPX достаточно успешной проверки `-accel-check`. Условия совместимости гипервизоров описаны в [документации Android Emulator](https://developer.android.com/studio/run/emulator-acceleration).

## 6. Создание и запуск эмулятора

В Android Studio откройте **Tools → Device Manager → Create Virtual Device**. Укажите параметры:

| Параметр | Значение |
|---|---|
| Профиль устройства | Medium Phone |
| Версия Android | 17 |
| API Level | 37 |
| System Image | Google Play, x86_64 |
| Имя AVD | `Medium_Phone_API_37.0` |

Скачайте системный образ и завершите создание устройства. Запустите эмулятор через Device Manager или из отдельного окна PowerShell:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd Medium_Phone_API_37.0
```

После загрузки Android проверьте подключение устройства:

```powershell
adb devices -l
```

Ожидаемое состояние устройства — `emulator-5554 device`. Фактический UDID зависит от запущенных эмуляторов.

Проверьте завершение загрузки и версию Android:

```powershell
adb -s emulator-5554 shell getprop sys.boot_completed
adb -s emulator-5554 shell getprop ro.build.version.release
adb -s emulator-5554 shell getprop ro.build.version.sdk
```

Ожидаемые значения: `1`, `17`, `37`.

Если ADB показывает состояние `offline`, перезапустите ADB при отсутствии активных тестов:

```powershell
adb kill-server
adb start-server
adb devices -l
```

## 7. Установка Wikipedia

Скачайте APK с [официального сайта Wikimedia](https://releases.wikimedia.org/mobile/android/wikipedia/stable/). Для тестирования использована версия `50624-r-2026-12-11`, файл `wikipedia-50624-r-2026-12-11.apk`.

Установите приложение на запущенный эмулятор:

```powershell
adb -s emulator-5554 install "$env:USERPROFILE\Downloads\wikipedia-50624-r-2026-12-11.apk"
adb -s emulator-5554 shell pm path org.wikipedia
```

При успешной установке ADB выведет `Success`, а команда `pm path` — путь к APK.

Откройте Wikipedia на эмуляторе, завершите первоначальную настройку, оставьте English основным языком Wikipedia и стандартную панель действий статьи. Закройте приветственные окна и предложения о добавлении виджета поиска. Используйте отдельный тестовый эмулятор с гостевым режимом приложения.

## 8. Установка и запуск Appium

В PowerShell с переменными из раздела 4 установите проверенные версии сервера и драйвера:

```powershell
npm install -g appium@4.1.0
appium --version
appium driver install uiautomator2@10.8.6
appium driver list --installed
appium driver doctor uiautomator2
```

В выводе `doctor` количество обязательных исправлений должно быть равно нулю. FFmpeg и GStreamer для текущих сценариев являются необязательными компонентами.

Запустите Appium в PowerShell с настроенной переменной `ANDROID_HOME` (раздел 4). Сервер использует локальный адрес и порт 4723:

```powershell
appium --address 127.0.0.1 --port 4723
```

Из другого терминала проверьте состояние сервера:

```powershell
Invoke-RestMethod -Uri "http://127.0.0.1:4723/status" | ConvertTo-Json -Depth 5
```

В ответе ожидаются `ready: true` и версия Appium 4.1.0. Оставьте сервер и эмулятор запущенными.

## 9. Appium Inspector

Appium Inspector использовался при разработке тестов для получения структуры экранов и локаторов. Этот шаг нужен при исследовании интерфейса или отладке локаторов; готовый набор тестов запускается самостоятельно.

Установите Appium Inspector и заполните параметры подключения:

| Параметр | Значение |
|---|---|
| Remote Host | `127.0.0.1` |
| Remote Port | `4723` |
| Remote Path | `/` |
| SSL | Off |

Вставьте JSON с capabilities:

```json
{
  "platformName": "Android",
  "appium:automationName": "UiAutomator2",
  "appium:deviceName": "Medium_Phone_API_37.0",
  "appium:udid": "emulator-5554",
  "appium:appPackage": "org.wikipedia",
  "appium:appWaitActivity": "org.wikipedia.*",
  "appium:noReset": true
}
```

Нажмите **Start Session**. Для исследования нужного экрана откройте его в эмуляторе, обновите App Source в Inspector и сохраните XML при необходимости.

Завершите сессию Inspector перед запуском тестов.

## 10. Конфигурация мобильных тестов

Параметры хранятся в `src/test/resources/config.properties`:

```properties
mobile.appium.url=http://127.0.0.1:4723
mobile.platform.name=Android
mobile.automation.name=UiAutomator2
mobile.app.package=org.wikipedia
mobile.timeout.seconds=30
mobile.wait.for.idle.timeout.ms=2000
mobile.device.name=Medium_Phone_API_37.0
mobile.udid=emulator-5554
mobile.adb.path=auto
mobile.app.wait.activity=org.wikipedia.*
mobile.new.command.timeout.seconds=120
```

В исходном файле архива задан локальный путь `D:/Android/SDK/platform-tools/adb.exe`. Приведённый выше переносимый вариант использует `mobile.adb.path=auto` для поиска ADB через `ANDROID_HOME`, `ANDROID_SDK_ROOT` и `Path`. При необходимости можно указать полный путь к `adb.exe`. Укажите имя AVD и UDID своего устройства, если они отличаются от примера.

Параметры можно передавать при запуске через `-D`, сохраняя исходный файл конфигурации. Например:

```powershell
.\gradlew.bat mobileTest "-Dmobile.adb.path=auto"
```

## 11. Запуск мобильных тестов

Убедитесь, что эмулятор загружен, Wikipedia установлена, Appium Server запущен и сессия Inspector завершена. В терминале IntelliJ IDEA задайте переменные из раздела 4, затем из корня проекта выполните:

```powershell
.\gradlew.bat mobileTest
```

Перед созданием сессии Appium класс `MobileEnvironmentValidator` проверяет Java, доступность Appium Server, ADB, подключение и загрузку устройства, наличие Wikipedia. В консоль выводятся версии сервера, локального пакета UiAutomator2 (при наличии), ADB, Android, API Level и Wikipedia, а также модель устройства и ABI.

Успешная проверка завершается сообщением:

```text
[PASS] Mobile environment is ready.
```

При ошибке обязательной проверки выполнение набора останавливается с диагностическим сообщением. Appium Server и эмулятор запускаются вручную. Команды ADB при необходимости запускают служебный процесс ADB.

Запуск отдельного мобильного теста:

```powershell
.\gradlew.bat mobileTest --tests "org.wikipedia.testing.tests.mobile.MobileSearchTest.shouldOpenArticle"
```

Набор включает 10 сценариев и 11 тестовых запусков с учётом параметризации. Тесты выполняются последовательно; одна сессия Appium создаётся на тестовый класс. Между методами приложение перезапускается, данные и языковые настройки сохраняются. Используется отдельная тестовая статья Java version history. После успешной проверки сохранения тест удаляет её из стандартного списка.

HTML-отчёт: `build/reports/tests/mobileTest/index.html`. При ошибках сохраняются скриншоты и XML интерфейса в `build/ui-diagnostics/android/`.

## 12. Повторный запуск после настройки

После перезагрузки компьютера достаточно выполнить следующие действия:

1. Запустить ранее созданный Android Emulator и дождаться загрузки Android.
2. В PowerShell задать переменные из раздела 4 и запустить Appium Server командой `appium --address 127.0.0.1 --port 4723`.
3. Открыть проект в IntelliJ IDEA, задать те же переменные в терминале IDE и выполнить `.\gradlew.bat mobileTest` из его корня.

Для веб-тестов используется отдельная команда `.\gradlew.bat test`.

Матрица CI включает Android 16 и Android 17, три настольных браузера и мобильную эмуляцию Chrome. Подробности приведены в [CI.md](CI.md).


## 13. Полный прогон и отчёт Allure

Установите Allure CLI через npm:

```powershell
npm install -g allure@3.34.1
allure --version
```

Проверенная версия Allure CLI — 3.34.1.

Запуск Web UI, Mobile UI и API одной командой:

```powershell
.\gradlew.bat test mobileTest apiTest --continue
```

Запуск полного набора в headless-режиме Web UI:

```powershell
.\gradlew.bat test mobileTest apiTest --continue "-Dweb.headless=true"
```

Для запуска группы smoke добавьте `"-PtestGroup=smoke"`. Группа regression включает полный набор. В каждом вызове Gradle результаты предыдущего прогона Allure удаляются один раз перед тестированием. Для общего отчёта запускайте нужные наборы одной командой.

```powershell
allure generate build/allure-results
allure open
```

Скриншоты и исходное представление интерфейса прикрепляются при падении UI-теста. Для API сохраняются запросы и ответы.

## 14. Настройки и диагностика

Системные свойства `web.*`, `mobile.*` и `api.*`, переданные через `-D`, имеют приоритет над `config.properties`.

| Параметр | Значение по умолчанию / назначение |
|---|---|
| `web.base.url`, `web.article.base.url` | `https://www.wikipedia.org/`, `https://en.wikipedia.org` |
| `web.browser`, `web.headless` | `chrome`, `false` |
| `web.timeout.seconds` | 20 |
| `web.window.width`, `web.window.height` | 1920, 1080 |
| `web.mobile.emulation` | `false`, поддерживается Chrome |
| `web.mobile.width`, `web.mobile.height`, `web.mobile.pixel.ratio` | 390, 844, 3 |
| `api.base.url`, `api.timeout.seconds` | `https://en.wikipedia.org/`, 20 |
| `api.user.agent` | Идентификатор учебного проекта, задан в конфигурации |
| `-PtestGroup` | `smoke` или `regression`; без параметра запускается весь набор |
| `-PwebForks` | 1 по умолчанию, допустимо 1–3; для внешнего сайта рекомендуется последовательный запуск |

API-тесты требуют только Java и сетевого доступа: `.\gradlew.bat apiTest`.

| Симптом | Проверка и действие |
|---|---|
| Appium недоступен | Проверить `/status`, порт 4723 и журнал сервера |
| ADB не найден | Проверить `ANDROID_HOME`, путь к `adb.exe` и параметр `mobile.adb.path` |
| Устройство отсутствует или offline | `adb devices -l`, проверить UDID и завершение загрузки |
| Wikipedia отсутствует | `adb shell pm path org.wikipedia`, установить APK и завершить onboarding |
| Тайм-аут элемента UI | Открыть отчёт Gradle, скриншот и HTML/XML из `build/ui-diagnostics/` |
| HTTP 429 | Проверить доступность Wikipedia через workflow Connectivity Diagnostics, прекратить повторные запросы при ограничении |
| Gradle Wrapper в Linux без права исполнения | В локальном Git выполнить `git update-index --chmod=+x gradlew`, затем зафиксировать изменение |

Для повторной диагностики отдельного мобильного сценария можно использовать фильтр `--tests "*MobileNavigationTest.shouldOpenArticleFromHistory"`. Отдельный успешный запуск полезен при исследовании нестабильности; состояние приложения между методами сохраняется.

Описание сценариев: [TESTING.md](TESTING.md). Автоматизация: [CI.md](CI.md). [Вернуться к README](../README.md).
