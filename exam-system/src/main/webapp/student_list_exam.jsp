<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    Object guardObj = session.getAttribute("loginUser");
    com.henu.exam.entity.User guardUser = (guardObj instanceof com.henu.exam.entity.User) ? (com.henu.exam.entity.User) guardObj : null;
    if (guardUser == null || guardUser.getRole() == null || guardUser.getRole() != 3) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
    request.setAttribute("pageTitle", "考试列表");
    request.setAttribute("contentPage", "student_list_exam_body.jsp");
%>
<jsp:include page="base.jsp" flush="true"/>
