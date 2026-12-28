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
import security.HtmlEscape;

/**
 * Updates crowd status for a location.
 * Note: Original implementation generated a random demo count when no live
 * vision count was provided; this behavior is preserved only when no valid
 * people_count parameter is supplied, and explicitly documented as simulated.
 */
@WebServlet("/CrowdDensityServlet")
@MultipartConfig
public class CrowdDensityServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String location = request.getParameter("location");
        if (location == null || location.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing location parameter.");
            return;
        }
        location = location.trim();

        int peopleCount;
        String rawCount = request.getParameter("people_count");
        if (rawCount != null && !rawCount.trim().isEmpty()) {
            try {
                peopleCount = Math.max(0, Integer.parseInt(rawCount.trim()));
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid people_count parameter.");
                return;
            }
        } else {
            peopleCount = (int) (Math.random() * 20 + 5);
        }

        String density;
        if (peopleCount < 5) {
            density = "LOW";
        } else if (peopleCount < 15) {
            density = "MEDIUM";
        } else {
            density = "HIGH";
        }

        try (Connection con = DbClass.getConnect();
             PreparedStatement ps = con.prepareStatement(
                 "INSERT INTO crowd_status(location, people_count, density) VALUES (?, ?, ?) "
                 + "ON DUPLICATE KEY UPDATE people_count=?, density=?, last_updated=NOW()"
             )) {
            ps.setString(1, location);
            ps.setInt(2, peopleCount);
            ps.setString(3, density);
            ps.setInt(4, peopleCount);
            ps.setString(5, density);
            ps.executeUpdate();
        } catch (Exception e) {
            log("Failed to update crowd status.", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error.");
            return;
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
            "{\"count\":" + peopleCount + ",\"density\":\"" + HtmlEscape.jsonString(density) + "\"}"
        );
    }
}
