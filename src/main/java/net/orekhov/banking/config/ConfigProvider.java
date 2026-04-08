package net.orekhov.banking.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigProvider {

    private static final Properties PROPS = new Properties();

    static {
        String env = System.getProperty("test.env", "test");
        String fileName = env + ".properties";
        try (InputStream is = ConfigProvider.class.getClassLoader().getResourceAsStream(fileName)) {
            if (is != null) {
                PROPS.load(is);
            } else {
                throw new IllegalStateException("Config file not found: " + fileName);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load " + fileName + ": " + e.getMessage());
        }
    }

    private ConfigProvider() {}

    public static String get(String key, String defaultValue) {
        return System.getProperty(key, PROPS.getProperty(key, defaultValue));
    }

    public static String baseUrl() {
        return get("base.url", "http://localhost");
    }

    public static int port() {
        return Integer.parseInt(get("base.port", "8089"));
    }

    public static String basePath() {
        return get("base.path", "/api/v1");
    }

    public static int connectTimeout() {
        return Integer.parseInt(get("timeout.connect", "5000"));
    }

    public static int responseTimeout() {
        return Integer.parseInt(get("timeout.response", "10000"));
    }
}
