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
import security.PasswordUtil;

/**
 * User registration servlet with PBKDF2 password hashing and fixed redirects
 * to register.jsp (original code redirected to nonexistent userRegister.jsp).
 */
@WebServlet("/UserRegisterServlet")
public class UserRegisterServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        String name = trim(req.getParameter("name"));
        String email = trim(req.getParameter("email"));
        String phone = trim(req.getParameter("phone"));
        String city = trim(req.getParameter("city"));
        String password = req.getParameter("password");

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty()
                || city.isEmpty() || password == null || password.length() < 8) {
            resp.sendRedirect("register.jsp?error=invalid");
            return;
        }

        try (Connection con = DbClass.getConnect()) {
            try (PreparedStatement check = con.prepareStatement(
                "SELECT id FROM users WHERE email = ? OR phone = ?"
            )) {
                check.setString(1, email);
                check.setString(2, phone);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) {
                        resp.sendRedirect("register.jsp?error=duplicate");
                        return;
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO users(name, email, phone, city, password) VALUES(?,?,?,?,?)"
            )) {
                ps.setString(1, name);
                ps.setString(2, email);
                ps.setString(3, phone);
                ps.setString(4, city);
                ps.setString(5, PasswordUtil.hash(password));
                ps.executeUpdate();
            }

            resp.sendRedirect("userLogin.jsp?registered=success");
        } catch (Exception e) {
            log("User registration failed.", e);
            resp.sendRedirect("register.jsp?error=server");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
