package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import security.FileUploadUtil;

/**
 * Adds a monitored location with validated image upload stored outside the
 * executable WebContent directory and served via /ImageDisplay?category=locations.
 */
@WebServlet("/AddLocation")
@MultipartConfig(
    maxFileSize = 5L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 10L * 1024L * 1024L
)
public class AddLocation extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String name = trim(request.getParameter("name"));
            String desc = trim(request.getParameter("description"));
            String lat = trim(request.getParameter("latitude"));
            String lng = trim(request.getParameter("longitude"));

            Part filePart = request.getPart("image_file");
            String storedName = FileUploadUtil.saveValidatedUpload(
                filePart,
                "locations",
                null,
                FileUploadUtil.IMAGE_EXTENSIONS,
                FileUploadUtil.MAX_IMAGE_BYTES
            );
            String imagePath = storedName != null ? storedName : "";

            try (Connection conn = DbClass.getConnect();
                 PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO locations(name, description, image_url, latitude, longitude) VALUES (?,?,?,?,?)",
                     Statement.RETURN_GENERATED_KEYS
                 )) {
                ps.setString(1, name);
                ps.setString(2, desc);
                ps.setString(3, imagePath);
                ps.setString(4, lat);
                ps.setString(5, lng);
                ps.executeUpdate();

                int locationId = 0;
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        locationId = rs.getInt(1);
                    }
                }

                try (PreparedStatement notifyPs = conn.prepareStatement(
                    "INSERT INTO notifications(type, reference_id) VALUES (?,?)"
                )) {
                    notifyPs.setString(1, "NEW_LOCATION");
                    notifyPs.setInt(2, locationId);
                    notifyPs.executeUpdate();
                }
            }

            response.sendRedirect("viewLocations.jsp");
        } catch (IllegalArgumentException e) {
            log("Rejected invalid location upload.", e);
            response.sendRedirect("addLocation.jsp?error=invalid_file");
        } catch (Exception e) {
            log("Failed to add location.", e);
            response.sendRedirect("addLocation.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
