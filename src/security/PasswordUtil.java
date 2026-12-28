package security;

import DBConnection.AppConfig;
import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing utility using standard Java (JDK 11+) PBKDF2WithHmacSHA256.
 *
 * Stored format:
 *   pbkdf2_sha256$<iterations>$<saltBase64>$<hashBase64>
 *
 * Security notes:
 * - Constant-time verification via MessageDigest.isEqual.
 * - Legacy plaintext verification is DISABLED by default and only enabled
 *   when ALLOW_LEGACY_PLAINTEXT_LOGIN=true is explicitly set for migration.
 * - Never accepts passwords via command-line arguments.
 */
public final class PasswordUtil {

    private static final String PREFIX = "pbkdf2_sha256";
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    public static String hash(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        char[] chars = plainPassword.toCharArray();
        try {
            return hash(chars);
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public static String hash(char[] plainPassword) {
        if (plainPassword == null || plainPassword.length == 0) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derived = pbkdf2(plainPassword, salt, ITERATIONS, KEY_BITS);
        return PREFIX + "$" + ITERATIONS + "$"
            + Base64.getEncoder().encodeToString(salt) + "$"
            + Base64.getEncoder().encodeToString(derived);
    }

    public static boolean isHashed(String stored) {
        return stored != null && stored.startsWith(PREFIX + "$");
    }

    public static boolean verify(String plainPassword, String stored) {
        if (plainPassword == null || stored == null || stored.isEmpty()) {
            return false;
        }
        if (!isHashed(stored)) {
            if (!AppConfig.isLegacyPlaintextLoginAllowed()) {
                return false;
            }
            return MessageDigest.isEqual(
                plainPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                stored.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 4) {
            return false;
        }
        char[] chars = plainPassword.toCharArray();
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            byte[] actual = pbkdf2(chars, salt, iterations, expected.length * 8);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        } finally {
            Arrays.fill(chars, '\0');
        }
    }

    public static boolean needsRehash(String stored) {
        return !isHashed(stored);
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyBits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyBits);
            try {
                SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITHM);
                return skf.generateSecret(spec).getEncoded();
            } finally {
                spec.clearPassword();
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 hashing failed.", e);
        }
    }

    /**
     * Interactive hash generator (refuses command-line password arguments).
     */
    public static void main(String[] args) throws IOException {
        if (args.length > 0) {
            System.err.println("ERROR: Do not pass passwords via command-line arguments.");
            System.err.println("Run interactively with no arguments: java -cp <classpath> security.PasswordUtil");
            System.exit(1);
        }
        Console console = System.console();
        char[] pw;
        if (console != null) {
            pw = console.readPassword("Enter password to hash: ");
        } else {
            System.err.print("WARNING: No interactive console; input may echo. Enter password: ");
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            String line = reader.readLine();
            pw = line != null ? line.toCharArray() : new char[0];
        }
        if (pw == null || pw.length == 0) {
            System.err.println("ERROR: Password must not be empty.");
            System.exit(1);
        }
        try {
            System.out.println(hash(pw));
        } finally {
            Arrays.fill(pw, '\0');
        }
    }
}
