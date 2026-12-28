package servlets;

import java.io.IOException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Placeholder endpoint preserved for route compatibility.
 *
 * Original servlet executed `python recognize.py <tempFile>` via
 * Runtime.getRuntime().exec(), but recognize.py was not included in the
 * original source project and executing unsanitized subprocesses from an HTTP
 * request handler poses a security risk.
 */
@WebServlet("/FindMissingPersonServlet")
public class FindMissingPersonServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.setStatus(HttpServletResponse.SC_NOT_IMPLEMENTED);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(
            "{\"found\":false,\"error\":\"Live frame recognition script (recognize.py) is not included in this build. Use WebContent/run_crowd_monitoring.py for standalone webcam monitoring.\"}"
        );
    }
}
