package org.wikipedia.testing.utils;

import org.openqa.selenium.json.Json;
import org.wikipedia.testing.config.TestConfig;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Проверяет готовность локального Android-окружения в режиме чтения. */
public final class MobileEnvironmentValidator {
    private static final Duration HTTP_TIMEOUT = Duration.ofSeconds(5);
    private static final long ADB_TIMEOUT_SECONDS = 15;
    private static final boolean WINDOWS = System.getProperty("os.name").startsWith("Windows");

    private MobileEnvironmentValidator() {
    }

    public static void validate() {
        System.out.println("\n=== Mobile environment check ===");
        try {
            String udid = TestConfig.get("mobile.udid");
            String appPackage = TestConfig.get("mobile.app.package");
            if (!"Android".equalsIgnoreCase(TestConfig.get("mobile.platform.name"))
                    || !"UiAutomator2".equalsIgnoreCase(TestConfig.get("mobile.automation.name"))) {
                throw failure("Expected Android / UiAutomator2 in config.properties.");
            }
            if (!appPackage.matches("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)+")) {
                throw failure("Invalid mobile.app.package: " + appPackage);
            }
            if (Runtime.version().feature() < 17) {
                throw failure("Java 17 or newer is required.");
            }
            printCheckResult("Java: " + System.getProperty("java.version"));
            printCheckResult("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.arch"));
            checkAppium();
            reportLocalDriverVersion();
            String adb = resolveAdb();
            printCheckResult("ADB executable: " + adb);
            printCheckResult("ADB: " + runAdb(adb, "version").replace("\n", " | "));
            checkDevice(adb, udid);
            String android = deviceCommand(adb, udid, "getprop", "ro.build.version.release");
            String api = deviceCommand(adb, udid, "getprop", "ro.build.version.sdk");
            if (android.isBlank() || !api.matches("[1-9][0-9]*")) {
                throw failure("Cannot determine Android version/API for " + udid + ".");
            }
            printCheckResult("Android: " + android + " (API " + api + ")");
            printCheckResult("Model: " + deviceCommand(adb, udid, "getprop", "ro.product.model"));
            printCheckResult("ABI: " + deviceCommand(adb, udid, "getprop", "ro.product.cpu.abi"));
            checkPackage(adb, udid, appPackage);
            System.out.println("[PASS] Mobile environment is ready.\n");
        } catch (RuntimeException e) {
            System.err.println("[FAIL] Mobile environment check: " + e.getMessage());
            throw e;
        }
    }

    private static void checkAppium() {
        String base = TestConfig.getHttpUrl("mobile.appium.url").replaceAll("/+$", "");
        URI endpoint = URI.create(base + "/status");
        HttpRequest request = HttpRequest.newBuilder(endpoint).timeout(HTTP_TIMEOUT).GET().build();
        HttpResponse<String> response;
        try {
            response = HttpClient.newBuilder().connectTimeout(HTTP_TIMEOUT).build()
                    .send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw failure("Appium Server is unreachable at " + base
                    + ". Start Appium manually and verify mobile.appium.url. (" + e.getClass().getSimpleName() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw failure("Appium status check interrupted.", e);
        }
        if (response.statusCode() != 200) {
            throw failure("Appium status endpoint " + endpoint + " returned HTTP "
                    + response.statusCode() + ". Verify server URL and base path.");
        }
        Object status;
        try {
            status = new Json().toType(response.body(), Object.class);
        } catch (RuntimeException e) {
            throw failure("Invalid JSON from Appium status endpoint: " + endpoint, e);
        }
        if (!(status instanceof Map<?, ?> statusMap) || !(statusMap.get("value") instanceof Map<?, ?> value)
                || !(value.get("ready") instanceof Boolean ready)) {
            throw failure("Unexpected Appium status response at " + endpoint + ".");
        }
        if (!ready) {
            throw failure("Appium reports ready=false: " + value.get("message"));
        }
        Object version = value.get("build") instanceof Map<?, ?> build ? build.get("version") : null;
        printCheckResult("Appium Server: " + base + " (version " + (version == null ? "not reported" : version) + ", ready=true)");
    }

    // Определяем версию локально установленного драйвера. Запущенный сервер может использовать другую версию.
    private static void reportLocalDriverVersion() {
        String appiumHome = System.getenv("APPIUM_HOME");
        Path home = appiumHome == null || appiumHome.isBlank()
                ? Path.of(System.getProperty("user.home"), ".appium") : Path.of(appiumHome);
        Path manifest = home.resolve("node_modules/appium-uiautomator2-driver/package.json");
        try {
            Object manifestData = new Json().toType(Files.readString(manifest), Object.class);
            if (manifestData instanceof Map<?, ?> metadata && metadata.get("version") != null) {
                printCheckResult("UiAutomator2 driver (local package): " + metadata.get("version"));
                return;
            }
        } catch (IOException | RuntimeException ignored) {
            // Сервер может использовать другой APPIUM_HOME или другой каталог установки.
        }
        System.out.println("[WARN] Local UiAutomator2 version unavailable. Verify with appium driver list --installed if needed.");
    }

    private static String resolveAdb() {
        String configured = TestConfig.get("mobile.adb.path");
        if (!"auto".equalsIgnoreCase(configured)) {
            Path path = Path.of(configured);
            if (!Files.isRegularFile(path) || (!WINDOWS && !Files.isExecutable(path))) {
                throw failure("ADB not found or not executable at " + path + ". Check mobile.adb.path.");
            }
            return path.toAbsolutePath().toString();
        }
        String executable = WINDOWS ? "adb.exe" : "adb";
        for (String name : List.of("ANDROID_HOME", "ANDROID_SDK_ROOT")) {
            String root = System.getenv(name);
            if (root != null && !root.isBlank()) {
                Path candidate = Path.of(root, "platform-tools", executable);
                if (Files.isRegularFile(candidate) && (WINDOWS || Files.isExecutable(candidate))) {
                    return candidate.toAbsolutePath().toString();
                }
            }
        }
        return executable; // ProcessBuilder ищет ADB через PATH.
    }

    private static void checkDevice(String adb, String udid) {
        String devices = runAdb(adb, "devices", "-l");
        String state = null;
        for (String line : devices.lines().toList()) {
            String[] fields = line.trim().split("\\s+");
            if (fields.length >= 2 && udid.equals(fields[0])) {
                state = fields[1];
                break;
            }
        }
        if (state == null) {
            throw failure("Android device " + udid + " not found. Start the emulator or connect the device manually.\nADB devices:\n" + devices);
        }
        if (!"device".equals(state)) {
            throw failure("Android device " + udid + " is " + state + ". Resolve the ADB connection before testing.");
        }
        printCheckResult("Device: " + udid + " (ADB state: device)");
        if (!"1".equals(deviceCommand(adb, udid, "getprop", "sys.boot_completed"))) {
            throw failure("Android device " + udid + " has not completed booting. Wait for the Android home screen before running tests.");
        }
    }

    private static void checkPackage(String adb, String udid, String appPackage) {
        String paths = deviceCommand(adb, udid, "pm", "path", appPackage);
        if (paths.lines().noneMatch(line -> line.startsWith("package:"))) {
            throw failure("Package " + appPackage + " is not installed on " + udid + ". Install the official Wikipedia APK manually.");
        }
        String details = deviceCommand(adb, udid, "dumpsys", "package", appPackage);
        String versionName = extract(details, "(?m)^\\s*versionName=(\\S+)");
        String versionCode = extract(details, "(?m)^\\s*versionCode=(\\d+)");
        printCheckResult("Wikipedia: " + appPackage + " (versionName=" + versionName + ", versionCode=" + versionCode + ")");
    }

    private static String extract(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        return matcher.find() ? matcher.group(1) : "not reported";
    }

    private static String deviceCommand(String adb, String udid, String... args) {
        List<String> command = new ArrayList<>(List.of("-s", udid, "shell"));
        command.addAll(List.of(args));
        return runAdb(adb, command.toArray(String[]::new));
    }

    private static String runAdb(String adb, String... args) {
        List<String> command = new ArrayList<>();
        command.add(adb);
        command.addAll(List.of(args));
        Path output = null;
        Process process = null;
        try {
            // Перенаправляем вывод ADB в файл, чтобы предотвратить блокировку процесса при большом объёме данных.
            output = Files.createTempFile("wikipedia-adb-", ".log");
            process = new ProcessBuilder(command).redirectErrorStream(true)
                    .redirectOutput(output.toFile()).start();
            if (!process.waitFor(ADB_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw failure("ADB command timed out: " + String.join(" ", command));
            }
            String result = Files.readString(output, StandardCharsets.UTF_8).strip().replace("\r\n", "\n");
            if (process.exitValue() != 0) {
                // При отсутствии пакета команда pm path может завершиться с кодом 1.
                if (args.length == 6 && "pm".equals(args[3]) && "path".equals(args[4])
                        && (result.isBlank() || result.contains("Unknown package"))) {
                    return result;
                }
                throw failure("ADB command failed (exit " + process.exitValue() + "): "
                        + String.join(" ", command) + "\n" + result);
            }
            return result;
        } catch (IOException e) {
            throw failure("Cannot execute ADB or read its output. Check mobile.adb.path, ANDROID_HOME or PATH: " + adb, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw failure("ADB check interrupted.", e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            if (output != null) {
                try {
                    Files.deleteIfExists(output);
                } catch (IOException ignored) {
                    output.toFile().deleteOnExit();
                }
            }
        }
    }

    private static void printCheckResult(String message) {
        System.out.println("[OK] " + message);
    }

    private static IllegalStateException failure(String message) {
        return new IllegalStateException(message);
    }

    private static IllegalStateException failure(String message, Throwable cause) {
        return new IllegalStateException(message, cause);
    }
}
