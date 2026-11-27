<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User loginUser = (User) session.getAttribute("loginUser");
    if (loginUser == null) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }
    Integer role = loginUser.getRole();
    if (role == null || (role != 1 && role != 2)) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "学生名单管理");
    request.setAttribute("contentPage", "teacher_student_list_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
