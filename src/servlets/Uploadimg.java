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
 * Uploads a photo for a missing-person record.
 * Fixes: SQL injection, unsafe is.available() reads, doGet() response commit
 * bug, nonexistent uploadpic.jsp redirect, shared static Getvalues usage, and
 * unrestricted file uploads.
 */
@WebServlet("/Uploadimg")
@MultipartConfig(
    maxFileSize = 5L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 10L * 1024L * 1024L
)
public class Uploadimg extends HttpServlet {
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
        Part filePart = request.getPart("photo");

        try {
            String storedImg = FileUploadUtil.saveValidatedUpload(
                filePart,
                "missingpeopleimg",
                "record_" + recordId,
                FileUploadUtil.IMAGE_EXTENSIONS,
                FileUploadUtil.MAX_IMAGE_BYTES
            );
            if (storedImg == null) {
                session.setAttribute("msg", "Please choose a valid image file.");
                response.sendRedirect("addMissingPeople.jsp");
                return;
            }

            try (Connection conn = DbClass.getConnect();
                 PreparedStatement ps = conn.prepareStatement(
                     "UPDATE missingpeople SET Image_Filename = ? WHERE id = ?"
                 )) {
                ps.setString(1, storedImg);
                ps.setInt(2, recordId);
                int updated = ps.executeUpdate();
                if (updated > 0) {
                    session.setAttribute("msg", "Image uploaded successfully.");
                } else {
                    session.setAttribute("msg", "Image failed to save.");
                }
                response.sendRedirect("addMissingPeople.jsp");
            }
        } catch (IllegalArgumentException e) {
            session.setAttribute("msg", "Invalid image file type or size.");
            response.sendRedirect("addMissingPeople.jsp");
        } catch (Exception e) {
            log("Failed to upload image.", e);
            session.setAttribute("msg", "Image upload failed.");
            response.sendRedirect("addMissingPeople.jsp");
        }
    }
}
