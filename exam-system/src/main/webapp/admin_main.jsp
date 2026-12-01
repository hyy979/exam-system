<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User loginUser = (User) session.getAttribute("loginUser");
    // 未登录，或角色不是管理员(role≠1)，都跳回管理员登录页
    Integer isAdmin = (loginUser == null) ? null : loginUser.getIsAdmin();
    if (loginUser == null || isAdmin == null || isAdmin != 1) {
        response.sendRedirect(request.getContextPath() + "/admin_login.jsp");
        return;
    }
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>管理员主页</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <style>
        body{
            padding-top:70px;
            min-height:100vh;
            display:flex;
            flex-direction:column;
        }
        .container-main{
            flex:1;
        }
    </style>
</head>
<body>
<%@ include file="header.jsp" %>

<div class="mt-5 text-center">
    <h2>欢迎来到管理员主页</h2>
    <p class="text-muted mt-3">后续将完善系统管理功能</p>
</div>

<%@ include file="footer.jsp" %>
</body>
</html>