package DBConnection;

/**
 * @deprecated Removed shared static mutable user email state to prevent
 * cross-user session leakage under concurrent requests.
 * Use {@code HttpSession#getAttribute("email")} instead.
 */
@Deprecated
public final class GetSet {

    private GetSet() {
    }

    public static String getEmail() {
        throw new UnsupportedOperationException(
            "Shared static GetSet.getEmail() is disabled for security. Use HttpSession."
        );
    }

    public static void setEmail(String email) {
        throw new UnsupportedOperationException(
            "Shared static GetSet.setEmail() is disabled for security. Use HttpSession."
        );
    }
}
