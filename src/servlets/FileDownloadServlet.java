package servlets;

import DBConnection.DbClass;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import security.FileUploadUtil;
import security.HtmlEscape;

/**
 * Authenticated, authorization-checked document downloader.
 * Fixes:
 * - Unauthenticated IDOR download vulnerability.
 * - Disk vs BLOB storage mismatch (AddMissingPeople stores filename on disk;
 *   previous FileDownloadServlet queried nonexistent file_data BLOB).
 * - Path traversal and Content-Disposition header injection.
 */
@WebServlet("/FileDownloadServlet")
public class FileDownloadServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("role") == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }
        String role = String.valueOf(session.getAttribute("role"));
        String sessionEmail = session.getAttribute("email") != null
            ? String.valueOf(session.getAttribute("email"))
            : "";

        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid record ID.");
            return;
        }

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT file_name, added_by_email FROM missingpeople WHERE id = ?"
             )) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Record not found.");
                    return;
                }

                String fileName = rs.getString("file_name");
                String ownerEmail = rs.getString("added_by_email");

                boolean allowed = "ADMIN".equals(role)
                    || "POLICE".equals(role)
                    || ("USER".equals(role) && ownerEmail != null && ownerEmail.equalsIgnoreCase(sessionEmail));
                if (!allowed) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
                    return;
                }

                if (fileName == null || fileName.trim().isEmpty()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "No document uploaded.");
                    return;
                }

                File docsDir = FileUploadUtil.getCategoryDir("missingpeopledocs");
                File target = FileUploadUtil.resolveSafeChild(docsDir, fileName.trim());
                if (target == null || !target.exists() || !target.isFile()) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND, "Document file not found.");
                    return;
                }

                String safeName = HtmlEscape.sanitizeFilenameHeader(target.getName());
                response.setContentType(FileUploadUtil.guessContentType(safeName));
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setHeader("Content-Disposition", "attachment; filename=\"" + safeName + "\"");
                response.setContentLengthLong(target.length());

                try (FileInputStream fis = new FileInputStream(target);
                     OutputStream os = response.getOutputStream()) {
                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = fis.read(buffer)) != -1) {
                        os.write(buffer, 0, read);
                    }
                    os.flush();
                }
            }
        } catch (Exception e) {
            log("Error downloading document.", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error downloading file.");
        }
    }
}
