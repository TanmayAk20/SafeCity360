package servlets;

import DBConnection.DbClass;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import security.FileUploadUtil;

/**
 * Police-branch handler to add a missing-person record.
 * Security improvements:
 * - Uses HttpSession email (replaces shared static GetSet / Getvalues).
 * - Validates and stores photo/document uploads outside WebContent/.
 * - Uses try-with-resources for JDBC connections and safe error redirects.
 */
@WebServlet("/AddMissingPeople")
@MultipartConfig(
    maxFileSize = 10L * 1024L * 1024L,
    fileSizeThreshold = 1024 * 1024,
    maxRequestSize = 20L * 1024L * 1024L
)
public class AddMissingPeople extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("email") == null) {
            response.sendRedirect("Branchlogin.jsp?error=unauthorized");
            return;
        }
        handleInsert(request, response, session, "addMissingPeople.jsp");
    }

    static void handleInsert(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession session,
            String redirectPage
    ) throws IOException, ServletException {
        String email = String.valueOf(session.getAttribute("email"));
        String fna = trim(request.getParameter("fname"));
        String lna = trim(request.getParameter("lname"));

        if (fna.isEmpty() || lna.isEmpty()) {
            session.setAttribute("msg", "First and last name are required.");
            response.sendRedirect(redirectPage);
            return;
        }

        Part photoPart = request.getPart("photo");
        Part docPart = request.getPart("docu");

        try (Connection conn = DbClass.getConnect()) {
            try (PreparedStatement check = conn.prepareStatement(
                "SELECT id FROM missingpeople WHERE First_Name = ? AND Last_Name = ?"
            )) {
                check.setString(1, fna);
                check.setString(2, lna);
                try (ResultSet r = check.executeQuery()) {
                    if (r.next()) {
                        session.setAttribute("msg", "Duplicate person name, record already exists.");
                        response.sendRedirect(redirectPage);
                        return;
                    }
                }
            }

            int id = 0;
            try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO missingpeople ("
                + "added_by_email, First_Name, Last_Name, Father_Full_Name, Mother_Full_Name, Relative_Full_Name, "
                + "Age, Gender, Eye_Colour, Hair_Colour, Height_IN_CM, Weight_IN_KG, Blood_Group, "
                + "Birth_Mark, Phone_Number, Address, City, State, Nationality, Occupation, "
                + "Last_Seen_Location, Date_Of_Missing, Image_Filename, file_name"
                + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS
            )) {
                ps.setString(1, email);
                ps.setString(2, fna);
                ps.setString(3, lna);
                ps.setString(4, trim(request.getParameter("faname")));
                ps.setString(5, trim(request.getParameter("Momname")));
                ps.setString(6, trim(request.getParameter("relname")));
                ps.setObject(7, parseIntOrNull(request.getParameter("age")), Types.INTEGER);
                ps.setString(8, trim(request.getParameter("gender")));
                ps.setString(9, trim(request.getParameter("eyecol")));
                ps.setString(10, trim(request.getParameter("hcol")));
                ps.setObject(11, parseIntOrNull(request.getParameter("ht")), Types.INTEGER);
                ps.setObject(12, parseIntOrNull(request.getParameter("wt")), Types.INTEGER);
                ps.setString(13, trim(request.getParameter("bgrp")));
                ps.setString(14, trim(request.getParameter("birthmrk")));
                ps.setString(15, trim(request.getParameter("phno")));
                ps.setString(16, trim(request.getParameter("add")));
                ps.setString(17, trim(request.getParameter("city")));
                ps.setString(18, trim(request.getParameter("state")));
                ps.setString(19, trim(request.getParameter("nation")));
                ps.setString(20, trim(request.getParameter("occup")));
                ps.setString(21, trim(request.getParameter("lastloc")));
                ps.setString(22, trim(request.getParameter("dom")));
                ps.setString(23, "");
                ps.setString(24, "");
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        id = keys.getInt(1);
                    }
                }
            }

            session.setAttribute("last_missing_id", id);
            session.setAttribute("last_missing_name", fna + " " + lna);

            if (photoPart != null && photoPart.getSize() > 0) {
                String folderKey = "record_" + id;
                String storedPhoto = FileUploadUtil.saveValidatedUpload(
                    photoPart,
                    "missingpeopleimg",
                    folderKey,
                    FileUploadUtil.IMAGE_EXTENSIONS,
                    FileUploadUtil.MAX_IMAGE_BYTES
                );
                if (storedPhoto != null) {
                    try (PreparedStatement ups = conn.prepareStatement(
                        "UPDATE missingpeople SET Image_Filename = ? WHERE id = ?"
                    )) {
                        ups.setString(1, storedPhoto);
                        ups.setInt(2, id);
                        ups.executeUpdate();
                    }
                }
            }

            if (docPart != null && docPart.getSize() > 0) {
                String storedDoc = FileUploadUtil.saveValidatedUpload(
                    docPart,
                    "missingpeopledocs",
                    null,
                    FileUploadUtil.DOC_EXTENSIONS,
                    FileUploadUtil.MAX_DOC_BYTES
                );
                if (storedDoc != null) {
                    try (PreparedStatement ups = conn.prepareStatement(
                        "UPDATE missingpeople SET file_name = ? WHERE id = ?"
                    )) {
                        ups.setString(1, storedDoc);
                        ups.setInt(2, id);
                        ups.executeUpdate();
                    }
                }
            }

            session.setAttribute("msg", "Record inserted successfully.");
            response.sendRedirect(redirectPage);
        } catch (IllegalArgumentException e) {
            session.setAttribute("msg", "Invalid input or disallowed file upload.");
            response.sendRedirect(redirectPage);
        } catch (Exception e) {
            request.getServletContext().log("Failed to add missing person record.", e);
            session.setAttribute("msg", "Unable to save record. Please try again.");
            response.sendRedirect(redirectPage);
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static Integer parseIntOrNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return Integer.parseInt(value.trim());
    }
}
