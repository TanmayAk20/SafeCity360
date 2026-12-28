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

@WebServlet("/DeletePoliceHelpline")
public class DeletePoliceHelpline extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp?error=invalid");
            return;
        }

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM police_helpline WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp");
        } catch (Exception e) {
            log("Failed to delete police helpline record.", e);
            response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp?error=server");
        }
    }
}
