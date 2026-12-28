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
import security.HtmlEscape;

@WebServlet("/CrowdReadServlet")
public class CrowdReadServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String location = req.getParameter("location");
        int count = 0;
        String density = "--";

        if (location != null && !location.trim().isEmpty()) {
            try (Connection con = DbClass.getConnect();
                 PreparedStatement ps = con.prepareStatement(
                     "SELECT people_count, density FROM crowd_status WHERE location = ?"
                 )) {
                ps.setString(1, location.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        count = rs.getInt(1);
                        String rawDensity = rs.getString(2);
                        if (rawDensity != null) {
                            density = rawDensity;
                        }
                    }
                }
            } catch (Exception e) {
                log("Failed to read crowd status.", e);
            }
        }

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(
            "{\"count\":" + count + ",\"density\":\"" + HtmlEscape.jsonString(density) + "\"}"
        );
    }
}
