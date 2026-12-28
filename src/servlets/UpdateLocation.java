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
import jakarta.servlet.http.Part;
import security.FileUploadUtil;

/**
 * Updates a monitored location. Fixes original directory mismatch where
 * AddLocation saved to /locations and UpdateLocation saved to /uploads.
 */
@WebServlet("/UpdateLocation")
@MultipartConfig(
    maxFileSize = 5L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 10L * 1024L * 1024L
)
public class UpdateLocation extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            int id = Integer.parseInt(request.getParameter("id"));
            String name = trim(request.getParameter("name"));
            String desc = trim(request.getParameter("description"));
            String latitude = trim(request.getParameter("latitude"));
            String longitude = trim(request.getParameter("longitude"));
            String oldImage = trim(request.getParameter("old_image"));

            Part filePart = request.getPart("image_file");
            String finalImagePath = oldImage;
            if (filePart != null && filePart.getSize() > 0) {
                String storedName = FileUploadUtil.saveValidatedUpload(
                    filePart,
                    "locations",
                    null,
                    FileUploadUtil.IMAGE_EXTENSIONS,
                    FileUploadUtil.MAX_IMAGE_BYTES
                );
                if (storedName != null) {
                    finalImagePath = storedName;
                }
            }

            try (Connection conn = DbClass.getConnect();
                 PreparedStatement ps = conn.prepareStatement(
                     "UPDATE locations SET name=?, description=?, image_url=?, latitude=?, longitude=? WHERE id=?"
                 )) {
                ps.setString(1, name);
                ps.setString(2, desc);
                ps.setString(3, finalImagePath);
                ps.setString(4, latitude);
                ps.setString(5, longitude);
                ps.setInt(6, id);
                ps.executeUpdate();
            }

            response.sendRedirect("viewLocations.jsp");
        } catch (IllegalArgumentException e) {
            log("Rejected invalid location update upload.", e);
            response.sendRedirect("viewLocations.jsp?error=invalid_file");
        } catch (Exception e) {
            log("Failed to update location.", e);
            response.sendRedirect("viewLocations.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
