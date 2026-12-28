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
import jakarta.servlet.http.HttpSession;
import security.PasswordUtil;

/**
 * Administrator login servlet backed by the database admins table and
 * PBKDF2WithHmacSHA256 password verification.
 *
 * Removes the original hardcoded admin email/password check and creates an
 * authenticated HttpSession (role = ADMIN) while preventing session fixation.
 */
@WebServlet("/AdminLogin")
public class AdminLogin extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            response.sendRedirect("Adminlogin.jsp?error=1");
            return;
        }
        email = email.trim();

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT id, name, email, password_hash FROM admins WHERE email = ?"
             )) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int adminId = rs.getInt("id");
                    String adminName = rs.getString("name");
                    String storedHash = rs.getString("password_hash");

                    if (PasswordUtil.verify(password, storedHash)) {
                        if (PasswordUtil.needsRehash(storedHash)) {
                            try (PreparedStatement up = conn.prepareStatement(
                                "UPDATE admins SET password_hash = ? WHERE id = ?"
                            )) {
                                up.setString(1, PasswordUtil.hash(password));
                                up.setInt(2, adminId);
                                up.executeUpdate();
                            }
                        }

                        HttpSession old = request.getSession(false);
                        if (old != null) {
                            old.invalidate();
                        }
                        HttpSession session = request.getSession(true);
                        session.setAttribute("admin_id", adminId);
                        session.setAttribute("admin_name", adminName);
                        session.setAttribute("email", email);
                        session.setAttribute("role", "ADMIN");
                        response.sendRedirect("welcomeAdmin.jsp");
                        return;
                    }
                }
            }
            response.sendRedirect("Adminlogin.jsp?error=1");
        } catch (Exception e) {
            log("Admin login failed due to server/configuration error.", e);
            response.sendRedirect("Adminlogin.jsp?error=server");
        }
    }
}
