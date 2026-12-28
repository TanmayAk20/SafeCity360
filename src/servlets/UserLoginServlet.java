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
import jakarta.servlet.http.HttpSession;
import security.PasswordUtil;

/**
 * Public user login servlet with PBKDF2 password verification, optional
 * controlled legacy plaintext migration, session fixation protection, and
 * fixed error redirects back to userLogin.jsp (not welcomeUser.jsp).
 */
@WebServlet("/UserLoginServlet")
public class UserLoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            resp.sendRedirect("userLogin.jsp?error=1");
            return;
        }
        email = email.trim();

        try (Connection con = DbClass.getConnect();
             PreparedStatement ps = con.prepareStatement(
                 "SELECT id, name, email, password FROM users WHERE email = ?"
             )) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int userId = rs.getInt("id");
                    String userName = rs.getString("name");
                    String storedPassword = rs.getString("password");

                    if (PasswordUtil.verify(password, storedPassword)) {
                        if (PasswordUtil.needsRehash(storedPassword)) {
                            try (PreparedStatement up = con.prepareStatement(
                                "UPDATE users SET password = ? WHERE id = ?"
                            )) {
                                up.setString(1, PasswordUtil.hash(password));
                                up.setInt(2, userId);
                                up.executeUpdate();
                            }
                        }

                        HttpSession old = req.getSession(false);
                        if (old != null) {
                            old.invalidate();
                        }
                        HttpSession session = req.getSession(true);
                        session.setAttribute("user_id", userId);
                        session.setAttribute("user_name", userName);
                        session.setAttribute("role", "USER");
                        session.setAttribute("email", email);

                        resp.sendRedirect("welcomeUser.jsp");
                        return;
                    }
                }
            }
            resp.sendRedirect("userLogin.jsp?error=1");
        } catch (Exception e) {
            log("User login failed due to server/configuration error.", e);
            resp.sendRedirect("userLogin.jsp?error=server");
        }
    }
}
