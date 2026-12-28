<%@page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%--
  Legacy route redirect.
  The original viewBranchDetails.jsp queried a legacy `police` table (not
  present in the active schema) and displayed a Password column in HTML.
  Active police branch/camp management is implemented in viewPoliceHelpline.jsp.
--%>
<%
    response.sendRedirect(request.getContextPath() + "/viewPoliceHelpline.jsp");
%>
