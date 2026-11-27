<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "学生名单管理");
    request.setAttribute("contentPage", "teacher_student_list_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
