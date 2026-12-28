package servlets;

/**
 * @deprecated Removed shared static mutable record state to prevent
 * cross-user data leakage under concurrent requests.
 * Use {@code HttpSession} or request-scoped attributes instead.
 */
@Deprecated
public final class Getvalues {

    private Getvalues() {
    }

    public static String getName() {
        throw new UnsupportedOperationException(
            "Shared static Getvalues.getName() is disabled for security. Use HttpSession."
        );
    }

    public static void setName(String name) {
        throw new UnsupportedOperationException(
            "Shared static Getvalues.setName() is disabled for security. Use HttpSession."
        );
    }

    public static int getId() {
        throw new UnsupportedOperationException(
            "Shared static Getvalues.getId() is disabled for security. Use HttpSession."
        );
    }

    public static void setId(int id) {
        throw new UnsupportedOperationException(
            "Shared static Getvalues.setId() is disabled for security. Use HttpSession."
        );
    }
}
