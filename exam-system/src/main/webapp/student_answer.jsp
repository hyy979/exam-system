<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    if (session.getAttribute("stuId") == null && session.getAttribute("loginUser") == null) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "答题与答案上传");
    request.setAttribute("contentPage", "student_answer_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
