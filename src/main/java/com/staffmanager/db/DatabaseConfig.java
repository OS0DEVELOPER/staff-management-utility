package com.staffmanager.db;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Resolves JDBC connection settings from environment variables, config.properties,
 * or an in-memory H2 MySQL-compatible database for testing/demo mode.
 */
public class DatabaseConfig {
    private final String url;
    private final String user;
    private final String password;
    private final boolean demoMode;

    public DatabaseConfig(String url, String user, String password, boolean demoMode) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.demoMode = demoMode;
    }

    public String getUrl() { return url; }
    public String getUser() { return user; }
    public String getPassword() { return password; }
    public boolean isDemoMode() { return demoMode; }

    public static DatabaseConfig h2MySqlMode(String dbName) {
        String url = "jdbc:h2:mem:" + dbName + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        return new DatabaseConfig(url, "sa", "", true);
    }

    public static DatabaseConfig loadDefault(boolean forceDemo) {
        if (forceDemo || "true".equalsIgnoreCase(System.getenv("STAFF_DEMO_MODE"))) {
            return h2MySqlMode("staff_demo");
        }

        Properties props = new Properties();
        Path configPath = Path.of("config.properties");
        if (Files.exists(configPath)) {
            try (FileInputStream in = new FileInputStream(configPath.toFile())) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to env vars / defaults
            }
        }

        String url = envOrProp("STAFF_DB_URL", props, "db.url",
                "jdbc:mysql://localhost:3306/staff_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        String user = envOrProp("STAFF_DB_USER", props, "db.user", "root");
        String password = envOrProp("STAFF_DB_PASSWORD", props, "db.password", "");
        return new DatabaseConfig(url, user, password, false);
    }

    private static String envOrProp(String envKey, Properties props, String propKey, String fallback) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = props.getProperty(propKey);
        if (propVal != null && !propVal.isBlank()) {
            return propVal.trim();
        }
        return fallback;
    }
}
