<%@page import="java.sql.*, DBConnection.DbClass" %>
<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%
    try {
        int id = Integer.parseInt(request.getParameter("id"));
        try (Connection conn = DbClass.getConnect();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM missingpeople WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    } catch (Exception e) {
        application.log("Failed to delete missing person record.", e);
    }
    response.sendRedirect("viewmissingpeopleadmin.jsp");
%>
