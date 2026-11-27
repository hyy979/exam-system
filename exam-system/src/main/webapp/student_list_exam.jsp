<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("stuId") == null && session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "考试列表");
    request.setAttribute("contentPage", "student_list_exam_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
