package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Loads a police helpline record into a request-scoped Map so JDBC resources
 * are safely closed before forwarding to editPoliceHelpline.jsp.
 */
@WebServlet("/EditPoliceHelpline")
public class EditPoliceHelpline extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendRedirect("viewPoliceHelpline.jsp?error=invalid");
            return;
        }

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT id, station_name, officer_name, helpline_no, emergency_no, email, address, state, city, pincode FROM police_helpline WHERE id = ?"
             )) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    response.sendRedirect("viewPoliceHelpline.jsp?error=notfound");
                    return;
                }
                Map<String, String> record = new HashMap<String, String>();
                record.put("id", String.valueOf(rs.getInt("id")));
                record.put("station_name", rs.getString("station_name"));
                record.put("officer_name", rs.getString("officer_name"));
                record.put("helpline_no", rs.getString("helpline_no"));
                record.put("emergency_no", rs.getString("emergency_no"));
                record.put("email", rs.getString("email"));
                record.put("address", rs.getString("address"));
                record.put("state", rs.getString("state"));
                record.put("city", rs.getString("city"));
                record.put("pincode", rs.getString("pincode"));
                request.setAttribute("helpline", record);
            }
            RequestDispatcher rd = request.getRequestDispatcher("editPoliceHelpline.jsp");
            rd.forward(request, response);
        } catch (Exception e) {
            log("Failed to load police helpline record for editing.", e);
            response.sendRedirect("viewPoliceHelpline.jsp?error=server");
        }
    }
}
