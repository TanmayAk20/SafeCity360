package security;

import DBConnection.DbClass;
import java.io.Console;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Local-only one-time CLI bootstrap utility to create the initial Admin account.
 *
 * Security guarantees:
 * - NOT exposed over HTTP (no servlet/JSP endpoint exists).
 * - Requires local shell access with valid DB_* environment variables.
 * - Refuses to run if ANY row already exists in the `admins` table (auto-locked
 *   after first-time initialization).
 * - Never accepts passwords via command-line arguments.
 * - Uses masked interactive input when a console is available.
 * - Stores only a salted PBKDF2WithHmacSHA256 hash and never logs passwords or hashes.
 *
 * Usage:
 *   java -cp "<classes>;<mariadb-connector-jar>" security.AdminBootstrap
 */
public final class AdminBootstrap {

    private static final int MIN_PASSWORD_LENGTH = 10;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private AdminBootstrap() {
    }

    /**
     * Inserts the initial admin account if and only if the `admins` table is empty.
     *
     * @return true if the initial admin was created; false if bootstrap is locked.
     */
    public static boolean bootstrapInitialAdmin(
            Connection conn,
            String name,
            String email,
            char[] password
    ) throws SQLException {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Admin name must not be empty.");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("A valid admin email address is required.");
        }
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                "Admin password must be at least " + MIN_PASSWORD_LENGTH + " characters."
            );
        }

        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            int existingCount = 0;
            try (PreparedStatement countPs = conn.prepareStatement("SELECT COUNT(*) FROM admins");
                 ResultSet rs = countPs.executeQuery()) {
                if (rs.next()) {
                    existingCount = rs.getInt(1);
                }
            }
            if (existingCount > 0) {
                conn.rollback();
                return false;
            }

            String hash = PasswordUtil.hash(password);
            try (PreparedStatement insertPs = conn.prepareStatement(
                "INSERT INTO admins (name, email, password_hash) VALUES (?, ?, ?)"
            )) {
                insertPs.setString(1, name.trim());
                insertPs.setString(2, email.trim().toLowerCase());
                insertPs.setString(3, hash);
                insertPs.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            System.err.println("ERROR: AdminBootstrap does not accept command-line arguments.");
            System.err.println("Passwords must NEVER be passed on the command line.");
            System.err.println("Run with no arguments: java -cp <classpath> security.AdminBootstrap");
            System.exit(1);
        }

        System.out.println("=== SafeCity360 - Initial Admin Bootstrap ===");
        Connection conn;
        try {
            conn = DbClass.getConnect();
        } catch (IllegalStateException e) {
            System.err.println("[CONFIG ERROR] " + e.getMessage());
            System.exit(1);
            return;
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Could not connect to MariaDB. Check DB_* environment variables.");
            System.exit(1);
            return;
        }

        try (Connection managed = conn) {
            try (PreparedStatement ps = managed.prepareStatement("SELECT COUNT(*) FROM admins");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    System.err.println(
                        "[LOCKED] An admin account already exists. Initial bootstrap is disabled."
                    );
                    System.exit(1);
                    return;
                }
            }

            Console console = System.console();
            if (console == null) {
                System.err.println(
                    "[ERROR] Interactive console not available. Run AdminBootstrap in a real terminal/PowerShell console so password input is masked."
                );
                System.exit(1);
                return;
            }

            String name = console.readLine("Admin display name: ");
            String email = console.readLine("Admin email address: ");
            char[] password = console.readPassword("Admin password (min 10 chars): ");
            char[] confirm = console.readPassword("Confirm password: ");
            if (password == null) {
                password = new char[0];
            }
            if (confirm == null) {
                confirm = new char[0];
            }

            try {
                if (!Arrays.equals(password, confirm)) {
                    System.err.println("[ERROR] Passwords do not match. No account created.");
                    System.exit(1);
                    return;
                }

                boolean created = bootstrapInitialAdmin(managed, name, email, password);
                if (created) {
                    System.out.println("[SUCCESS] Initial admin account created. Bootstrap is now locked.");
                } else {
                    System.err.println("[LOCKED] An admin account already exists. No account created.");
                    System.exit(1);
                }
            } finally {
                if (password != null) {
                    Arrays.fill(password, '\0');
                }
                if (confirm != null) {
                    Arrays.fill(confirm, '\0');
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println("[VALIDATION ERROR] " + e.getMessage());
            System.exit(1);
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to initialize admin account: SQLState=" + e.getSQLState());
            System.exit(1);
        }
    }
}
