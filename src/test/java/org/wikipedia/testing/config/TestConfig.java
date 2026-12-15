package org.wikipedia.testing.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Properties;

public final class TestConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream input = TestConfig.class
                .getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "config.properties not found");
            }

            PROPERTIES.load(input);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load configuration", e);
        }
    }

    private TestConfig() {
    }

    public static String get(String key) {
        String value = System.getProperty(key);

        if (value == null) {
            value = PROPERTIES.getProperty(key);
        }

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing configuration property: " + key);
        }

        return value.trim();
    }

    public static int getInt(String key) {
        String value = get(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid integer property: " + key, e);
        }
    }

    public static int getPositiveInt(String key) {
        int value = getInt(key);
        if (value <= 0) {
            throw new IllegalArgumentException("Property must be positive: " + key);
        }
        return value;
    }

    public static String getHttpUrl(String key) {
        String value = get(key);
        parseHttpUri(key, value);
        return value;
    }

    public static String getHttpOrigin(String key) {
        String value = get(key);
        URI uri = parseHttpUri(key, value);
        String path = uri.getRawPath();
        if ((!path.isEmpty() && !"/".equals(path))
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Expected HTTP origin without path: " + key);
        }
        return uri.getScheme() + "://" + uri.getRawAuthority();
    }

    private static URI parseHttpUri(String key, String value) {
        try {
            URI uri = URI.create(value);
            if (("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null && uri.getRawUserInfo() == null) {
                return uri;
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid HTTP URL property: " + key, e);
        }
        throw new IllegalArgumentException("Invalid HTTP URL property: " + key);
    }

    public static boolean getBoolean(String key) {
        String value = get(key);

        if (!"true".equalsIgnoreCase(value)
                && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException(
                    "Invalid boolean property: " + key);
        }

        return Boolean.parseBoolean(value);
    }
}
