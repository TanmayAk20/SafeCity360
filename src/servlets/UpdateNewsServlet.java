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

@WebServlet("/UpdateNewsServlet")
@MultipartConfig(
    maxFileSize = 5L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 10L * 1024L * 1024L
)
public class UpdateNewsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, ServletException {
        try {
            int id = Integer.parseInt(req.getParameter("id"));
            String title = trim(req.getParameter("title"));
            String city = trim(req.getParameter("city"));
            String desc = trim(req.getParameter("description"));
            String date = trim(req.getParameter("publish_date"));
            String imageName = trim(req.getParameter("oldImage"));

            Part imgPart = req.getPart("image");
            if (imgPart != null && imgPart.getSize() > 0) {
                String storedName = FileUploadUtil.saveValidatedUpload(
                    imgPart,
                    "city_news",
                    null,
                    FileUploadUtil.IMAGE_EXTENSIONS,
                    FileUploadUtil.MAX_IMAGE_BYTES
                );
                if (storedName != null) {
                    imageName = storedName;
                }
            }

            try (Connection con = DbClass.getConnect();
                 PreparedStatement ps = con.prepareStatement(
                     "UPDATE city_news SET title=?, description=?, city=?, image=?, publish_date=? WHERE id=?"
                 )) {
                ps.setString(1, title);
                ps.setString(2, desc);
                ps.setString(3, city);
                ps.setString(4, imageName);
                ps.setString(5, date);
                ps.setInt(6, id);
                ps.executeUpdate();
            }

            resp.sendRedirect("viewNewsAdmin.jsp");
        } catch (IllegalArgumentException e) {
            log("Rejected invalid news update upload.", e);
            resp.sendRedirect("viewNewsAdmin.jsp?error=invalid_file");
        } catch (Exception e) {
            log("Failed to update news item.", e);
            resp.sendRedirect("viewNewsAdmin.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
