package DBConnection;

import java.io.File;

/**
 * Centralized environment-based configuration loader.
 *
 * Security notes:
 * - Never stores hardcoded passwords, API keys, or insecure defaults.
 * - Reads values from process environment variables first, falling back to
 *   JVM system properties (e.g. -DDB_HOST=...) for Tomcat service setups.
 * - Fails safely with an IllegalStateException naming missing keys without
 *   ever printing secret values.
 */
public final class AppConfig {

    private AppConfig() {
    }

    public static String get(String key) {
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            value = System.getProperty(key);
        }
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }

    public static String getRequired(String key) {
        String value = get(key);
        if (value == null) {
            throw new IllegalStateException(
                "Missing required configuration environment variable: " + key
            );
        }
        return value;
    }

    public static String getOrDefault(String key, String fallback) {
        String value = get(key);
        return value != null ? value : fallback;
    }

    public static String getDbHost() {
        return getRequired("DB_HOST");
    }

    public static String getDbPort() {
        return getOrDefault("DB_PORT", "3306");
    }

    public static String getDbName() {
        return getOrDefault("DB_NAME", "tracion_tech");
    }

    public static String getDbUsername() {
        return getRequired("DB_USERNAME");
    }

    public static String getDbPassword() {
        // Explicit check: allow empty only if intentionally set via env var?
        // Reject missing/unset values to avoid silent insecure defaults.
        String value = System.getenv("DB_PASSWORD");
        if (value == null) {
            value = System.getProperty("DB_PASSWORD");
        }
        if (value == null || value.isEmpty()) {
            throw new IllegalStateException(
                "Missing required configuration environment variable: DB_PASSWORD"
            );
        }
        return value;
    }

    public static String getJdbcUrl() {
        String host = getDbHost();
        String port = getDbPort();
        String name = getDbName();
        return "jdbc:mariadb://" + host + ":" + port + "/" + name;
    }

    /**
     * Returns the base storage directory for user-uploaded files.
     * Always resolves outside the executable WebContent directory unless
     * explicitly configured via UPLOAD_BASE_DIR.
     */
    public static File getUploadBaseDir() {
        String configured = get("UPLOAD_BASE_DIR");
        File baseDir;
        if (configured != null) {
            baseDir = new File(configured);
        } else {
            baseDir = new File(System.getProperty("java.io.tmpdir"), "traciontech_uploads");
        }
        if (!baseDir.exists()) {
            baseDir.mkdirs();
        }
        return baseDir;
    }

    /**
     * Controlled migration toggle for legacy plaintext password rows.
     * Defaults to false so plaintext passwords are rejected unless explicitly
     * enabled during a one-time account migration window.
     */
    public static boolean isLegacyPlaintextLoginAllowed() {
        return "true".equalsIgnoreCase(get("ALLOW_LEGACY_PLAINTEXT_LOGIN"));
    }
}
