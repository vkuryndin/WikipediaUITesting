# Настройка окружения на Windows

Я разрабатывал проект и запускал автоматизированные тесты в Windows 10 x64, поэтому инструкция по настройке окружения и запуску тестов подготовлена для этой операционной системы. Все команды приведены для PowerShell.

## 1. Программное обеспечение

В таблице приведены программные средства и их версии, использованные при разработке и локальном запуске автоматизированных тестов.

| Компонент | Версия | Назначение | Источник |
|---|---|---|---|
| JDK (Eclipse Temurin) | 17.0.21.1 | Компиляция и выполнение тестов | [Adoptium](https://adoptium.net/) |
| IntelliJ IDEA | — | Среда разработки | [JetBrains](https://www.jetbrains.com/idea/download/) |
| Git | — | Работа с репозиторием | [Git for Windows](https://git-scm.com/download/win) |
| Gradle Wrapper | 9.8.0 | Сборка проекта и запуск тестов | Репозиторий проекта |
| Node.js / npm | 24.15.0 / 11.12.1 | Установка Appium и Allure | [Node.js](https://nodejs.org/) |
| Android Studio | Rabbit 3 (2026.2.3) | Настройка Android SDK и виртуальных устройств | [Android Developers](https://developer.android.com/studio) |
| Android SDK и Emulator | API 37.0 / 37.3.10.0 | Эмуляция Android 17 | SDK Manager |
| AEHD | 2.2.0 | Аппаратное ускорение эмулятора | [Релизы AEHD](https://github.com/google/android-emulator-hypervisor-driver/releases) |
| Appium Server / UiAutomator2 | 4.1.0 / 10.8.6 | Автоматизация мобильных тестов | npm / Appium CLI |
| Appium Inspector | 2026.12.1 | Исследование интерфейса и подбор локаторов | [GitHub Releases](https://github.com/appium/appium-inspector/releases) |
| Wikipedia APK | 50624-r-2026-12-11 | Тестируемое мобильное приложение | [Wikimedia](https://releases.wikimedia.org/mobile/android/wikipedia/stable/) |
| Allure CLI | 3.34.1 | Формирование отчётов | npm |

Веб-тесты выполняются в Chrome, Firefox и Edge. Подбор и загрузка совместимых драйверов выполняются средствами Selenium Manager. Особенности настройки ChromeDriver описаны в разделе 3.

## 2. Подготовка проекта

Клонируйте репозиторий WikipediaUITesting с GitHub и откройте его в IntelliJ IDEA как Gradle-проект.

В настройках IDE выберите JDK 17 в качестве Project SDK и Gradle JVM. Для Gradle используйте Wrapper из репозитория.

В терминале IDE из корня проекта выполните:

```powershell
.\gradlew.bat compileTestJava
```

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

HTML-отчёт: `build/reports/tests/test/index.html`.

### Настройка ChromeDriver

При первом запуске Chrome возникла сетевая ошибка загрузки ChromeDriver через Selenium Manager (`NoSuchDriverException`). Для установленной версии Chrome был скачан [ChromeDriver 158.0.8127.107 для Windows x64](https://storage.googleapis.com/chrome-for-testing-public/158.0.8127.107/win64/chromedriver-win64.zip). Файл `chromedriver.exe` из архива был помещён в кеш Selenium Manager:

```text
%USERPROFILE%\.cache\selenium\chromedriver\win64\158.0.8127.107\chromedriver.exe
```

Для другой версии Chrome совместимый драйвер можно выбрать на странице [Chrome for Testing](https://googlechromelabs.github.io/chrome-for-testing/).

## 4. Установка Android SDK

Установите Android Studio. Откройте **Tools → SDK Manager**. Запомните путь к Android SDK, указанный в поле **Android SDK Location**.

На вкладке **SDK Platforms** установите Android 17 (API 37). На вкладке **SDK Tools** установите:

- Android SDK Platform-Tools;
- Android SDK Build-Tools;
- Android SDK Command-line Tools;
- Android Emulator.

В моём локальном окружении используются Android Emulator 37.3.10.0 и ADB 37.0.3.

В PowerShell задайте `ANDROID_HOME` для текущего сеанса, указав путь из поля Android SDK Location:

```powershell
$env:ANDROID_HOME = Read-Host "Android SDK Location"
$env:Path = "$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\emulator;$env:Path"
```

Повторяйте настройку переменных в новых окнах PowerShell, из которых запускаются Appium, эмулятор или мобильные тесты.

## 5. Аппаратное ускорение эмулятора

Для запуска Android Emulator требуется аппаратная виртуализация Intel VT-x или AMD-V. Её состояние можно проверить в диспетчере задач Windows на вкладке «Производительность → ЦП».

Проверьте доступность гипервизора:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -accel-check
```

При настройке Android Emulator возникла проблема с аппаратным ускорением через Intel HAXM. Для её решения был установлен Android Emulator Hypervisor Driver (AEHD) 2.2.0. Выбор AEHD позволил использовать аппаратное ускорение эмулятора и сохранить работоспособность VMware Workstation.

Порядок установки AEHD:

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

## 6. Конфигурация и запуск эмулятора

Для локального тестирования использовалось виртуальное устройство `Medium_Phone_API_37.0` со следующими параметрами:

| Параметр | Значение |
|---|---|
| Профиль устройства | Medium Phone |
| Версия Android | 17 |
| API Level | 37 |
| System Image | Google Play, x86_64 |
| Имя AVD | `Medium_Phone_API_37.0` |

Запустите эмулятор из отдельного окна PowerShell с переменной `ANDROID_HOME`, заданной по разделу 4:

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

## 7. Установка приложения Wikipedia

Скачайте APK с [официального сайта Wikimedia](https://releases.wikimedia.org/mobile/android/wikipedia/stable/). Для тестирования использована версия `50624-r-2026-12-11`, файл `wikipedia-50624-r-2026-12-11.apk`.

Установите приложение на запущенный эмулятор:

```powershell
adb -s emulator-5554 install "$env:USERPROFILE\Downloads\wikipedia-50624-r-2026-12-11.apk"
adb -s emulator-5554 shell pm path org.wikipedia
```

При успешной установке ADB выведет `Success`, а команда `pm path` — путь к APK.

Откройте Wikipedia на эмуляторе, завершите первоначальную настройку, оставьте English основным языком Wikipedia и стандартную панель действий статьи. Закройте приветственные окна и предложения о добавлении виджета поиска. Используйте отдельный тестовый эмулятор с гостевым режимом приложения.

## 8. Установка и запуск Appium

В PowerShell с переменными из раздела 4 установите Appium и UiAutomator2:

```powershell
npm install -g appium@4.1.0
appium driver install uiautomator2@10.8.6
appium driver doctor uiautomator2
```

В выводе `doctor` количество обязательных исправлений должно быть равно нулю.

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

В процессе разработки мобильных тестов Appium Inspector использовался для изучения структуры интерфейса Wikipedia, определения атрибутов элементов, подбора локаторов и их проверки на разных экранах приложения. Полученные локаторы использованы при реализации Page Objects.

При работе с Appium Inspector использовались следующие параметры подключения:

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
mobile.adb.path=D:/Android/SDK/platform-tools/adb.exe
mobile.app.wait.activity=org.wikipedia.*
mobile.new.command.timeout.seconds=120
```

В моём локальном окружении указан путь `D:/Android/SDK/platform-tools/adb.exe`. Для другого расположения SDK скорректируйте `mobile.adb.path` или задайте `auto` для поиска ADB через переменные окружения и PATH. Имя AVD и UDID должны соответствовать используемому устройству.

## 11. Запуск мобильных тестов

Убедитесь, что эмулятор загружен, Wikipedia установлена, Appium Server запущен и сессия Inspector завершена. В терминале IntelliJ IDEA задайте переменные из раздела 4, затем из корня проекта выполните:

```powershell
.\gradlew.bat mobileTest
```

Перед созданием сессии Appium класс `MobileEnvironmentValidator` проверяет Java, доступность Appium Server, ADB, подключение и загрузку устройства, наличие Wikipedia. В консоль выводятся версии сервера, драйвера UiAutomator2 (если удалось определить его версию), ADB, Android, API Level и Wikipedia, а также модель устройства и ABI.

Успешная проверка завершается сообщением:

```text
[PASS] Mobile environment is ready.
```

При ошибке обязательной проверки выполнение набора останавливается с диагностическим сообщением.

Запуск отдельного мобильного теста:

```powershell
.\gradlew.bat mobileTest --tests "org.wikipedia.testing.tests.mobile.MobileSearchTest.shouldOpenArticle"
```

HTML-отчёт: `build/reports/tests/mobileTest/index.html`. При ошибках сохраняются скриншоты и XML интерфейса в `build/ui-diagnostics/android/`.

## 12. Повторный запуск после перезагрузки компьютера

1. В отдельном PowerShell задайте `ANDROID_HOME` по разделу 4 и запустите эмулятор:

   ```powershell
   & "$env:ANDROID_HOME\emulator\emulator.exe" -avd Medium_Phone_API_37.0
   ```

2. Дождитесь загрузки Android. В другом PowerShell задайте `ANDROID_HOME` и PATH по разделу 4. При необходимости задайте `JAVA_HOME` для текущего сеанса:

   ```powershell
   $env:JAVA_HOME = Read-Host "JDK location"
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   ```

   Запустите Appium:

   ```powershell
   appium --address 127.0.0.1 --port 4723
   ```

3. Откройте проект в IntelliJ IDEA. В терминале IDE задайте переменные из раздела 4 и выполните:

   ```powershell
   .\gradlew.bat mobileTest
   ```

Оставьте эмулятор и Appium запущенными до завершения тестов.

## 13. Полный прогон и отчёт Allure

Установите Allure CLI через npm:

```powershell
npm install -g allure@3.34.1
```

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

Публикация отчётов и бейджей в GitHub Actions описана в [CI.md](CI.md).

## 14. Настройки и диагностика

Системные свойства `web.*`, `mobile.*` и `api.*`, переданные через `-D`, имеют приоритет над `config.properties`.

| Параметр | Значение по умолчанию / назначение |
|---|---|
| `web.base.url`, `web.article.base.url` | `https://www.wikipedia.org/`, `https://en.wikipedia.org` |
| `web.browser`, `web.headless` | `chrome`, `false` |
| `web.timeout.seconds` | 20 (ожидание элементов) |
| `web.page.load.timeout.seconds` | 300 (загрузка страницы) |
| `web.window.width`, `web.window.height` | 1920, 1080 |
| `web.mobile.emulation` | `false`, поддерживается Chrome |
| `web.mobile.width`, `web.mobile.height`, `web.mobile.pixel.ratio` | 390, 844, 3 |
| `api.base.url`, `api.timeout.seconds` | `https://en.wikipedia.org/`, 20 |
| `api.user.agent` | Идентификатор учебного проекта, задан в конфигурации |
| `-PtestGroup` | `smoke` или `regression`; без параметра запускается весь набор |
| `-PwebForks` | 1 по умолчанию, допустимо 1–3; для внешнего сайта рекомендуется последовательный запуск |

Запуск API-тестов: `.\gradlew.bat apiTest`.

| Симптом | Проверка и действие |
|---|---|
| Appium недоступен | Проверить `/status`, порт 4723 и журнал сервера |
| ADB не найден | Проверить `ANDROID_HOME`, путь к `adb.exe` и параметр `mobile.adb.path` |
| Устройство отсутствует или offline | `adb devices -l`, проверить UDID и завершение загрузки |
| Wikipedia отсутствует | `adb shell pm path org.wikipedia`, установить APK и завершить первоначальную настройку |
| Тайм-аут поисковых подсказок | Два сценария автоматически повторяют запрос один раз, кроме распознанной страницы HTTP 429; детали доступны в Allure |
| Тайм-аут элемента UI | Открыть отчёт Gradle, скриншот и HTML/XML из `build/ui-diagnostics/` |
| HTTP 429 | Проверить доступность Wikipedia через workflow Connectivity Diagnostics, прекратить повторные запросы при ограничении |
| Gradle Wrapper в Linux без права исполнения | В локальном Git выполнить `git update-index --chmod=+x gradlew`, затем зафиксировать изменение |

Для повторной диагностики отдельного мобильного сценария можно использовать фильтр `--tests "*MobileNavigationTest.shouldOpenArticleFromHistory"`.

Описание сценариев: [TESTING.md](TESTING.md). Автоматизация: [CI.md](CI.md). [Вернуться к README](../README.md).
