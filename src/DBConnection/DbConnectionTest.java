package DBConnection;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Standalone database connectivity and schema verification CLI utility.
 * Never prints database passwords or sensitive connection secrets.
 *
 * Usage:
 *   java -cp "<classes>;<mariadb-connector-jar>" DBConnection.DbConnectionTest
 */
public final class DbConnectionTest {

    private static final List<String> REQUIRED_TABLES = Arrays.asList(
        "admins",
        "users",
        "police_helpline",
        "missingpeople",
        "locations",
        "notifications",
        "city_news",
        "crowd_status",
        "camera_status",
        "findlog",
        "detected_weapons"
    );

    private DbConnectionTest() {
    }

    public static void main(String[] args) {
        System.out.println("=== SafeCity360 - Database Connection Test ===");

        String host;
        String port;
        String dbName;
        String user;
        try {
            host = AppConfig.getDbHost();
            port = AppConfig.getDbPort();
            dbName = AppConfig.getDbName();
            user = AppConfig.getDbUsername();
            AppConfig.getDbPassword(); // validate presence only; never print
        } catch (IllegalStateException e) {
            System.err.println("[CONFIG ERROR] " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.println("Target: jdbc:mariadb://" + host + ":" + port + "/" + dbName + " (user: " + user + ")");

        try (Connection conn = DbClass.getConnect()) {
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("[PASS] Connected to " + meta.getDatabaseProductName()
                + " " + meta.getDatabaseProductVersion());

            Set<String> present = new HashSet<String>();
            try (ResultSet rs = meta.getTables(dbName, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    present.add(rs.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
                }
            }

            List<String> missing = new ArrayList<String>();
            for (String table : REQUIRED_TABLES) {
                if (!present.contains(table)) {
                    missing.add(table);
                }
            }

            if (missing.isEmpty()) {
                System.out.println("[PASS] All " + REQUIRED_TABLES.size() + " required tables found.");
            } else {
                System.err.println("[FAIL] Missing required table(s): " + missing);
                System.err.println("Import database/schema.sql before starting the application.");
                System.exit(1);
            }
        } catch (SQLException e) {
            System.err.println("[FAIL] Database connection failed: SQLState=" + e.getSQLState()
                + ", ErrorCode=" + e.getErrorCode());
            System.exit(1);
        }
    }
}
