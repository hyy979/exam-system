<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User loginUser = (User) session.getAttribute("loginUser");
    Integer role = (loginUser == null) ? null : loginUser.getRole();
    Integer isAdmin = (loginUser == null) ? null : loginUser.getIsAdmin();
    boolean isAdminUser = (role != null && role == 1) || (isAdmin != null && isAdmin == 1);
    if (!isAdminUser) {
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
    .btn.btn-primary.entry-btn{
            min-width:160px;
            padding:10px 22px;
            font-size:14.5px;
            border-radius:8px;
            letter-spacing:0;
            margin-top:0;
            box-shadow:none;
        }
        </style>
</head>
<body>
<%@ include file="header.jsp" %>

<div class="mt-5 text-center">
    <h2>欢迎来到管理员主页</h2>
    <p class="text-muted mt-3">系统配置、教师账号管理</p>
    <div class="mt-3 d-flex flex-wrap justify-content-center gap-2">
        <a href="admin_config.jsp" class="btn btn-primary entry-btn">系统配置</a>
        <a href="admin_teacher.jsp" class="btn btn-primary entry-btn">教师账号管理</a>
    </div>
</div>


<%@ include file="footer.jsp" %>
</body>
</html>