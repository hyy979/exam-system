<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/teacher_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "上机考试管理");
    request.setAttribute("contentPage", "teacher_exam_list_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
