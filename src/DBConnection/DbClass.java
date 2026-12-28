package DBConnection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC connection factory backed by environment variables via AppConfig.
 *
 * Security & lifecycle improvements:
 * - Removes hardcoded database root / empty password credentials.
 * - Removes shared static Connection singleton (not thread-safe).
 * - Callers should close returned connections using try-with-resources.
 */
public class DbClass {

    private static volatile boolean driverLoaded = false;

    private static synchronized void ensureDriverLoaded() throws ClassNotFoundException {
        if (driverLoaded) {
            return;
        }
        Class.forName("org.mariadb.jdbc.Driver");
        driverLoaded = true;
    }

    /**
     * Opens a new database connection using environment-configured credentials.
     * Callers must close the returned Connection (use try-with-resources).
     */
    public static Connection getConnect() throws SQLException {
        try {
            ensureDriverLoaded();
        } catch (ClassNotFoundException e) {
            throw new SQLException("MariaDB JDBC driver (org.mariadb.jdbc.Driver) not found on classpath.", e);
        }
        return DriverManager.getConnection(
            AppConfig.getJdbcUrl(),
            AppConfig.getDbUsername(),
            AppConfig.getDbPassword()
        );
    }
}
