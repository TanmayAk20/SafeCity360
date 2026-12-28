<%@page import="java.sql.*, DBConnection.DbClass" %>
<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
    String email = (session != null && session.getAttribute("email") != null)
        ? String.valueOf(session.getAttribute("email")) : "";
    try {
        int id = Integer.parseInt(request.getParameter("id"));
        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM missingpeople WHERE id = ? AND added_by_email = ?"
             )) {
            ps.setInt(1, id);
            ps.setString(2, email);
            ps.executeUpdate();
        }
    } catch (Exception e) {
        application.log("Failed to delete user missing person record.", e);
    }
    response.sendRedirect("userViewMissingPeople.jsp");
%>
