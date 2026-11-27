<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("stuId") == null && session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "学生考试主页");
    request.setAttribute("contentPage", "student_main_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
