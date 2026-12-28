package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import security.PasswordUtil;

/**
 * Adds a police helpline / branch account with hashed password storage and
 * safe error handling (never leaks raw exception details to HTTP responses).
 */
@WebServlet("/AddPoliceHelpline")
public class AddPoliceHelpline extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String helplineNo = trim(request.getParameter("helpline_no"));
        String email = trim(request.getParameter("email"));
        String password = request.getParameter("password");

        if (helplineNo.isEmpty() || email.isEmpty() || password == null || password.length() < 8) {
            response.sendRedirect("addPoliceHelpline.jsp?error=invalid");
            return;
        }

        try (Connection conn = DbClass.getConnect()) {
            try (PreparedStatement psCheck = conn.prepareStatement(
                "SELECT id FROM police_helpline WHERE helpline_no = ? OR email = ?"
            )) {
                psCheck.setString(1, helplineNo);
                psCheck.setString(2, email);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (rs.next()) {
                        response.sendRedirect("addPoliceHelpline.jsp?error=duplicate");
                        return;
                    }
                }
            }

            String insertSql =
                "INSERT INTO police_helpline (station_name, officer_name, helpline_no, emergency_no, email, password, address, location, state, city, pincode) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, trim(request.getParameter("station_name")));
                ps.setString(2, trim(request.getParameter("officer_name")));
                ps.setString(3, helplineNo);
                ps.setString(4, trim(request.getParameter("emergency_no")));
                ps.setString(5, email);
                ps.setString(6, PasswordUtil.hash(password));
                ps.setString(7, trim(request.getParameter("address")));
                ps.setString(8, trim(request.getParameter("location")));
                ps.setString(9, trim(request.getParameter("state")));
                ps.setString(10, trim(request.getParameter("city")));
                ps.setString(11, trim(request.getParameter("pincode")));

                int inserted = ps.executeUpdate();
                if (inserted > 0) {
                    response.sendRedirect("addPoliceHelpline.jsp?status=saved");
                } else {
                    response.sendRedirect("addPoliceHelpline.jsp?error=failed");
                }
            }
        } catch (Exception e) {
            log("Failed to add police helpline record.", e);
            response.sendRedirect("addPoliceHelpline.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
