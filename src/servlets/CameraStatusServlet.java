package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/CameraStatusServlet")
public class CameraStatusServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String location = req.getParameter("location");
        boolean active = false;

        if (location != null && !location.trim().isEmpty()) {
            try (Connection con = DbClass.getConnect();
                 PreparedStatement ps = con.prepareStatement(
                     "SELECT is_active FROM camera_status WHERE location = ?"
                 )) {
                ps.setString(1, location.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        active = rs.getBoolean(1);
                    }
                }
            } catch (Exception e) {
                log("Failed to fetch camera status.", e);
            }
        }

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write("{\"active\":" + active + "}");
    }
}
