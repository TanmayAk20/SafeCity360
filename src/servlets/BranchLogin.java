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
 * Police branch login servlet using PreparedStatement (SQLi fix),
 * PBKDF2WithHmacSHA256 verification, optional controlled legacy migration,
 * and session fixation protection.
 */
@WebServlet("/BranchLogin")
public class BranchLogin extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        String password = request.getParameter("password");

        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            response.sendRedirect("Branchlogin.jsp?error=1");
            return;
        }
        email = email.trim();

        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT id, station_name, email, password FROM police_helpline WHERE email = ?"
             )) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int policeId = rs.getInt("id");
                    String policeName = rs.getString("station_name");
                    String storedPassword = rs.getString("password");

                    if (PasswordUtil.verify(password, storedPassword)) {
                        if (PasswordUtil.needsRehash(storedPassword)) {
                            try (PreparedStatement up = conn.prepareStatement(
                                "UPDATE police_helpline SET password = ? WHERE id = ?"
                            )) {
                                up.setString(1, PasswordUtil.hash(password));
                                up.setInt(2, policeId);
                                up.executeUpdate();
                            }
                        }

                        HttpSession old = request.getSession(false);
                        if (old != null) {
                            old.invalidate();
                        }
                        HttpSession session = request.getSession(true);
                        session.setAttribute("police_id", policeId);
                        session.setAttribute("police_name", policeName);
                        session.setAttribute("role", "POLICE");
                        session.setAttribute("email", email);

                        response.sendRedirect("welcomeBranch.jsp");
                        return;
                    }
                }
            }
            response.sendRedirect("Branchlogin.jsp?error=1");
        } catch (Exception e) {
            log("Police branch login failed due to server/configuration error.", e);
            response.sendRedirect("Branchlogin.jsp?error=server");
        }
    }
}
