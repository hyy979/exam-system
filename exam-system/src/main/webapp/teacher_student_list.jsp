<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User loginUser = (User) session.getAttribute("loginUser");
    if (loginUser == null) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }
    Integer role = loginUser.getRole();
    Integer isAdmin = loginUser.getIsAdmin();
    boolean isStaff = (role != null && role == 2) || (isAdmin != null && isAdmin == 1);
    if (!isStaff) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }

    request.setAttribute("pageTitle", "学生名单管理");
    request.setAttribute("contentPage", "teacher_student_list_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
