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

@WebServlet("/AddNewsServlet")
@MultipartConfig(
    maxFileSize = 5L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 10L * 1024L * 1024L
)
public class AddNewsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            String title = trim(req.getParameter("title"));
            String city = trim(req.getParameter("city"));
            String desc = trim(req.getParameter("description"));
            String date = trim(req.getParameter("publish_date"));

            Part imagePart = req.getPart("image");
            String storedName = FileUploadUtil.saveValidatedUpload(
                imagePart,
                "city_news",
                null,
                FileUploadUtil.IMAGE_EXTENSIONS,
                FileUploadUtil.MAX_IMAGE_BYTES
            );

            try (Connection con = DbClass.getConnect();
                 PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO city_news(title, description, city, image, publish_date) VALUES(?,?,?,?,?)"
                 )) {
                ps.setString(1, title);
                ps.setString(2, desc);
                ps.setString(3, city);
                ps.setString(4, storedName != null ? storedName : "");
                ps.setString(5, date);
                ps.executeUpdate();
            }

            resp.sendRedirect("viewNewsAdmin.jsp");
        } catch (IllegalArgumentException e) {
            log("Rejected invalid news image upload.", e);
            resp.sendRedirect("addNews.jsp?error=invalid_file");
        } catch (Exception e) {
            log("Failed to add news item.", e);
            resp.sendRedirect("addNews.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
