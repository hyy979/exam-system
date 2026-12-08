<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "我的成绩");
    request.setAttribute("contentPage", "student_score_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
