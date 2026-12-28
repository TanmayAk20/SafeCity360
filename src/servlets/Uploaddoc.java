package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import security.FileUploadUtil;

/**
 * Uploads an identity/supporting document for a missing-person record.
 * Fixes: SQL injection, unsafe is.available() reads, doGet() response commit
 * bug, shared static Getvalues usage, and unrestricted uploads.
 */
@WebServlet("/Uploaddoc")
@MultipartConfig(
    maxFileSize = 10L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 15L * 1024L * 1024L
)
public class Uploaddoc extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("last_missing_id") == null) {
            response.sendRedirect("addMissingPeople.jsp?error=missing_record");
            return;
        }

        int recordId = (Integer) session.getAttribute("last_missing_id");
        Part filePart = request.getPart("docu");

        try {
            String storedDoc = FileUploadUtil.saveValidatedUpload(
                filePart,
                "missingpeopledocs",
                null,
                FileUploadUtil.DOC_EXTENSIONS,
                FileUploadUtil.MAX_DOC_BYTES
            );
            if (storedDoc == null) {
                session.setAttribute("msg", "Please choose a valid document file.");
                response.sendRedirect("uploaddoc.jsp");
                return;
            }

            try (Connection con = DbClass.getConnect();
                 PreparedStatement ps = con.prepareStatement(
                     "UPDATE missingpeople SET file_name = ? WHERE id = ?"
                 )) {
                ps.setString(1, storedDoc);
                ps.setInt(2, recordId);
                int updated = ps.executeUpdate();
                if (updated > 0) {
                    session.setAttribute("msg", "Document uploaded successfully.");
                    response.sendRedirect("addMissingPeople.jsp");
                } else {
                    session.setAttribute("msg", "Document failed to save.");
                    response.sendRedirect("uploaddoc.jsp");
                }
            }
        } catch (IllegalArgumentException e) {
            session.setAttribute("msg", "Invalid document file type or size.");
            response.sendRedirect("uploaddoc.jsp");
        } catch (Exception e) {
            log("Failed to upload document.", e);
            session.setAttribute("msg", "Document upload failed.");
            response.sendRedirect("uploaddoc.jsp");
        }
    }
}
