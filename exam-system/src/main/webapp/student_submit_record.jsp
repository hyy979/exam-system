<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    Object guardObj = session.getAttribute("loginUser");
    com.henu.exam.entity.User guardUser = (guardObj instanceof com.henu.exam.entity.User) ? (com.henu.exam.entity.User) guardObj : null;
    if (guardUser == null || guardUser.getRole() == null || guardUser.getRole() != 3) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "提交记录");
    request.setAttribute("contentPage", "student_submit_record_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
