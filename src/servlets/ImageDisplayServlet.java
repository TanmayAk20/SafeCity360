package servlets;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import security.FileUploadUtil;

/**
 * Safely serves stored images from outside WebContent/.
 * Fixes:
 * - Removes hardcoded C:/PoliceUploads/ Windows path.
 * - Eliminates path traversal via canonical base-directory containment checks.
 * - Requires an authenticated session (enforced here and by AuthFilter).
 * - Blocks public users from browsing arbitrary private missing-person images
 *   unless explicitly permitted by role.
 */
@WebServlet("/ImageDisplay")
public class ImageDisplayServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("role") == null) {
            resp.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }
        String role = String.valueOf(session.getAttribute("role"));

        String category = req.getParameter("category");
        if (category == null || category.trim().isEmpty()) {
            category = "missingpeopleimg";
        }
        category = category.trim();

        if (!FileUploadUtil.ALLOWED_CATEGORIES.contains(category)
                || "missingpeopledocs".equals(category)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        // Only ADMIN and POLICE may browse arbitrary missing-person images
        if ("missingpeopleimg".equals(category) && !"ADMIN".equals(role) && !"POLICE".equals(role)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Insufficient permissions.");
            return;
        }

        String folder = req.getParameter("folder");
        String file = req.getParameter("file");
        if (file == null || file.trim().isEmpty()) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing file parameter.");
            return;
        }

        File baseDir = FileUploadUtil.getCategoryDir(category);
        File target;
        if (folder != null && !folder.trim().isEmpty()) {
            target = FileUploadUtil.resolveSafeChild(baseDir, folder.trim(), file.trim());
        } else {
            target = FileUploadUtil.resolveSafeChild(baseDir, file.trim());
        }

        if (target == null || !target.exists() || !target.isFile()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Image not found.");
            return;
        }

        String contentType = FileUploadUtil.guessContentType(target.getName());
        if (!contentType.startsWith("image/")) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Unsupported file type.");
            return;
        }

        resp.setContentType(contentType);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setContentLengthLong(target.length());

        try (FileInputStream fis = new FileInputStream(target);
             OutputStream os = resp.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                os.write(buffer, 0, bytesRead);
            }
            os.flush();
        }
    }
}
