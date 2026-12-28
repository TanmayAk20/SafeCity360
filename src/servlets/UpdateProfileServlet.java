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
import jakarta.servlet.http.HttpSession;

@WebServlet("/UpdateProfileServlet")
public class UpdateProfileServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user_id") == null
                || !"USER".equals(session.getAttribute("role"))) {
            resp.sendRedirect("userLogin.jsp");
            return;
        }

        int userId = (Integer) session.getAttribute("user_id");
        String name = trim(req.getParameter("name"));
        String email = trim(req.getParameter("email"));
        String phone = trim(req.getParameter("phone"));
        String city = trim(req.getParameter("city"));

        if (name.isEmpty() || email.isEmpty()) {
            resp.sendRedirect("myProfile.jsp?error=invalid");
            return;
        }

        try (Connection con = DbClass.getConnect();
             PreparedStatement ps = con.prepareStatement(
                 "UPDATE users SET name=?, email=?, phone=?, city=? WHERE id=?"
             )) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
            ps.setString(4, city);
            ps.setInt(5, userId);
            ps.executeUpdate();

            session.setAttribute("user_name", name);
            session.setAttribute("email", email);
            resp.sendRedirect("myProfile.jsp?updated=true");
        } catch (Exception e) {
            log("Profile update failed.", e);
            resp.sendRedirect("myProfile.jsp?error=true");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
