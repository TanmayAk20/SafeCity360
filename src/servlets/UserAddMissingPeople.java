package servlets;

import java.io.IOException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * User handler to add a missing-person record. Delegates to the shared
 * validated handler in AddMissingPeople using session-scoped identity.
 */
@WebServlet("/UserAddMissingPeople")
@MultipartConfig(
    maxFileSize = 10L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 20L * 1024L * 1024L
)
public class UserAddMissingPeople extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("email") == null) {
            response.sendRedirect("userLogin.jsp?error=unauthorized");
            return;
        }
        AddMissingPeople.handleInsert(request, response, session, "userAddMissingPerson.jsp");
    }
}
