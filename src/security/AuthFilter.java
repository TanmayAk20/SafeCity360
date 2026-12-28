package security;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Centralized server-side authentication, authorization, and security-header filter.
 *
 * Enforces:
 * - Role-based access control for ADMIN, POLICE, and USER routes.
 * - Blocks direct HTTP access to scripts, notebooks, SQL files, and dotfiles.
 * - Adds basic hardening headers (nosniff, SAMEORIGIN, Referrer-Policy).
 */
@WebFilter("/*")
public class AuthFilter implements Filter {

    private static final Set<String> PUBLIC_PATHS = new HashSet<String>(Arrays.asList(
        "/",
        "/welcome.jsp",
        "/Adminlogin.jsp",
        "/Branchlogin.jsp",
        "/userLogin.jsp",
        "/register.jsp",
        "/AdminLogin",
        "/BranchLogin",
        "/UserLoginServlet",
        "/UserRegisterServlet",
        "/LogoutServlet"
    ));

    private static final Set<String> ADMIN_PATHS = new HashSet<String>(Arrays.asList(
        "/welcomeAdmin.jsp",
        "/addBranch.jsp",
        "/addLocation.jsp",
        "/addNews.jsp",
        "/addPoliceHelpline.jsp",
        "/adminCrowdView.jsp",
        "/deleteBranch.jsp",
        "/deletemissingpeopleadmin.jsp",
        "/editLocation.jsp",
        "/editNews.jsp",
        "/editPoliceHelpline.jsp",
        "/findLogAdmin.jsp",
        "/viewBranchDetails.jsp",
        "/viewLocations.jsp",
        "/viewmissingpeopleadmin.jsp",
        "/viewNewsAdmin.jsp",
        "/viewPoliceHelpline.jsp",
        "/AddLocation",
        "/UpdateLocation",
        "/DeleteLocation",
        "/AddNewsServlet",
        "/UpdateNewsServlet",
        "/DeleteNewsServlet",
        "/AddPoliceHelpline",
        "/EditPoliceHelpline",
        "/UpdatePoliceHelpline",
        "/DeletePoliceHelpline",
        "/CrowdDensityServlet"
    ));

    private static final Set<String> POLICE_PATHS = new HashSet<String>(Arrays.asList(
        "/welcomeBranch.jsp",
        "/addMissingPeople.jsp",
        "/deleteMissingPeople.jsp",
        "/policeCrowdView.jsp",
        "/policeViewLocations.jsp",
        "/uploaddoc.jsp",
        "/viewmissingpeople.jsp",
        "/viewNewsPolice.jsp",
        "/findLogBranch.jsp",
        "/AddMissingPeople",
        "/Uploaddoc",
        "/Uploadimg",
        "/FindMissingPersonPoliceServlet"
    ));

    private static final Set<String> USER_PATHS = new HashSet<String>(Arrays.asList(
        "/welcomeUser.jsp",
        "/myProfile.jsp",
        "/userAddMissingPerson.jsp",
        "/userCrowdView.jsp",
        "/userViewLocations.jsp",
        "/userViewMissingPeople.jsp",
        "/deleteMissingPeopleUser.jsp",
        "/viewNewsUser.jsp",
        "/UpdateProfileServlet",
        "/UserAddMissingPeople",
        "/FindMissingPersonServlet"
    ));

    private static final Set<String> AUTHENTICATED_SHARED_PATHS = new HashSet<String>(Arrays.asList(
        "/ImageDisplay",
        "/FileDownloadServlet",
        "/CameraStatusServlet",
        "/CrowdReadServlet"
    ));

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String ctx = request.getContextPath();
        String uri = request.getRequestURI();
        String path = uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
        if (path.isEmpty()) {
            path = "/";
        }
        String lower = path.toLowerCase(Locale.ROOT);

        // Block direct web access to source scripts, notebooks, SQL files, and dotfiles
        if (lower.endsWith(".py")
                || lower.endsWith(".ipynb")
                || lower.endsWith(".sql")
                || lower.endsWith(".env")
                || lower.contains("/.env")
                || lower.contains("/.ipynb_checkpoints")
                || lower.contains("/.git")
                || lower.startsWith("/missingpeopleimg/")
                || lower.startsWith("/missingpeopledocs/")) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        // Allow static frontend assets and public entry/login routes
        if (PUBLIC_PATHS.contains(path) || isStaticAsset(lower)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        String role = (session != null && session.getAttribute("role") != null)
            ? String.valueOf(session.getAttribute("role"))
            : null;

        if (ADMIN_PATHS.contains(path)) {
            if (!"ADMIN".equals(role)) {
                response.sendRedirect(ctx + "/Adminlogin.jsp?error=unauthorized");
                return;
            }
            chain.doFilter(req, res);
            return;
        }

        if (POLICE_PATHS.contains(path)) {
            if (!"POLICE".equals(role)) {
                response.sendRedirect(ctx + "/Branchlogin.jsp?error=unauthorized");
                return;
            }
            chain.doFilter(req, res);
            return;
        }

        if (USER_PATHS.contains(path)) {
            if (!"USER".equals(role)) {
                response.sendRedirect(ctx + "/userLogin.jsp?error=unauthorized");
                return;
            }
            chain.doFilter(req, res);
            return;
        }

        if (AUTHENTICATED_SHARED_PATHS.contains(path)) {
            if (role == null) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
                return;
            }
            chain.doFilter(req, res);
            return;
        }

        // Deny by default for unknown JSP/servlet routes requiring protection
        if (lower.endsWith(".jsp") && role == null) {
            response.sendRedirect(ctx + "/welcome.jsp");
            return;
        }

        chain.doFilter(req, res);
    }

    private boolean isStaticAsset(String lowerPath) {
        return lowerPath.startsWith("/css/")
            || lowerPath.startsWith("/js/")
            || lowerPath.startsWith("/images/")
            || lowerPath.startsWith("/fonts/")
            || lowerPath.startsWith("/webfonts/");
    }

    @Override
    public void destroy() {
    }
}
