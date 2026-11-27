<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    Object contentPageAttr = request.getAttribute("contentPage");
    if (contentPageAttr == null || String.valueOf(contentPageAttr).trim().isEmpty()) {
        response.sendRedirect(request.getContextPath() + "/student_login.jsp");
        return;
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><%=request.getAttribute("pageTitle")!=null ? request.getAttribute("pageTitle") : "在线考试系统"%></title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body>
    <%@ include file="header.jsp" %>
    <div class="container container-main mt-4">
        <jsp:include page="${contentPage}" flush="true"/>
    </div>
    <%@ include file="footer.jsp" %>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
