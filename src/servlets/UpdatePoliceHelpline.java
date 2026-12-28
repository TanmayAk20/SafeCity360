package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/UpdatePoliceHelpline")
public class UpdatePoliceHelpline extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp?error=invalid");
            return;
        }

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE police_helpline SET station_name=?, officer_name=?, helpline_no=?, emergency_no=?, email=?, address=?, state=?, city=?, pincode=? WHERE id=?"
             )) {
            ps.setString(1, trim(request.getParameter("station_name")));
            ps.setString(2, trim(request.getParameter("officer_name")));
            ps.setString(3, trim(request.getParameter("helpline_no")));
            ps.setString(4, trim(request.getParameter("emergency_no")));
            ps.setString(5, trim(request.getParameter("email")));
            ps.setString(6, trim(request.getParameter("address")));
            ps.setString(7, trim(request.getParameter("state")));
            ps.setString(8, trim(request.getParameter("city")));
            ps.setString(9, trim(request.getParameter("pincode")));
            ps.setInt(10, id);
            ps.executeUpdate();
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp");
        } catch (Exception e) {
            log("Failed to update police helpline record.", e);
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
