<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%--
  Legacy route redirect.
  The original addBranch.jsp posted to an AddBranch servlet that was not
  included in the original source project. Active police branch/camp creation
  is implemented in addPoliceHelpline.jsp (/AddPoliceHelpline).
--%>
<%
    response.sendRedirect(request.getContextPath() + "/addPoliceHelpline.jsp");
%>
