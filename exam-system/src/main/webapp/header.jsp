<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<style>
    :root{
        --primary-gradient: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        --primary-color: #6366f1;
        --primary-hover: #5558e3;
        --bg-color: #f0f2ff;
        --card-bg: #ffffff;
        --text-main: #1f2937;
        --text-secondary: #4b5563;
        --border-color: #e5e7eb;
    }

    *{
        margin: 0;
        padding: 0;
        box-sizing: border-box;
    }

    body{
        padding-top: 68px;
        min-height: 100vh;
        display: flex;
        flex-direction: column;
        background-color: var(--bg-color);
        color: var(--text-main);
        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
    }

    .container-main{
        flex: 1;
    }

    .navbar{
        background: var(--primary-gradient) !important;
        box-shadow: 0 4px 20px rgba(102, 126, 234, 0.25);
        height: 68px;
        backdrop-filter: blur(10px);
    }

    .navbar-brand{
        color: #ffffff !important;
        font-weight: 600;
        font-size: 19px;
        letter-spacing: 0.8px;
    }

    .nav-link{
        color: rgba(255, 255, 255, 0.85) !important;
        font-size: 15px;
        margin: 0 10px;
        transition: all 0.3s ease;
    }

    .nav-link:hover{
        color: #ffffff !important;
        transform: translateY(-1px);
    }

    .nav-user{
        color: #ffffff !important;
        font-weight: 600;
        cursor: default;
        opacity: 0.95;
    }

    .navbar-toggler{
        border-color: rgba(255,255,255,0.3);
    }

    .navbar-toggler-icon{
        background-image: url("data:image/svg+xml,%3csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 30 30'%3e%3cpath stroke='rgba%28255, 255, 255, 0.9%29' stroke-linecap='round' stroke-miterlimit='10' stroke-width='2' d='M4 7h22M4 15h22M4 23h22'/%3e%3c/svg%3e");
    }

    .card{
        border: none;
        border-radius: 16px;
        background: var(--card-bg);
        box-shadow: 0 8px 32px rgba(102, 126, 234, 0.12);
        overflow: hidden;
        transition: transform 0.3s ease, box-shadow 0.3s ease;
    }

    .card:hover{
        transform: translateY(-2px);
        box-shadow: 0 12px 40px rgba(102, 126, 234, 0.18);
    }

    .card-header{
        background: #ffffff;
        border-bottom: 1px solid #f3f4f6;
        padding: 24px 32px;
        font-weight: 500;
        font-size: 22px;
        color: var(--text-main);
        text-align: center;
    }

    .card-body{
        padding: 36px 40px;
    }

    .form-label{
        color: var(--text-secondary);
        font-size: 14px;
        font-weight: 500;
        margin-bottom: 10px;
        display: inline-block;
    }

    .form-control{
        border-radius: 10px;
        border: 1px solid var(--border-color);
        padding: 12px 16px;
        font-size: 14px;
        line-height: 1.5;
        transition: all 0.3s ease;
        background-color: #fafbff;
    }

    .form-control:focus{
        border-color: var(--primary-color);
        background-color: #ffffff;
        box-shadow: 0 0 0 4px rgba(99, 102, 241, 0.1);
        outline: none;
    }

    .card-body .mb-3{
        margin-bottom: 22px;
    }

    .btn-primary{
        background: var(--primary-gradient);
        border: none;
        border-radius: 10px;
        padding: 12px;
        font-size: 15px;
        font-weight: 500;
        letter-spacing: 1px;
        transition: all 0.3s ease;
        box-shadow: 0 4px 14px rgba(99, 102, 241, 0.3);
        margin-top: 8px;
    }

    .btn-primary:hover{
        transform: translateY(-1px);
        box-shadow: 0 6px 20px rgba(99, 102, 241, 0.4);
        filter: brightness(1.05);
    }

    .btn-primary:active{
        transform: translateY(0);
    }

    .alert{
        border-radius: 10px;
        border: none;
        box-shadow: 0 2px 12px rgba(0,0,0,0.06);
    }

    footer{
        color: #9ca3af;
        font-size: 13px;
        padding: 24px 0;
        text-align: center;
    }
</style>

<%@ page import="com.henu.exam.entity.User" %>
<%
    String hCtx = request.getContextPath();
    String hUri = request.getRequestURI() == null ? "" : request.getRequestURI();
    boolean hIsLoginPage = hUri.endsWith("_login.jsp");

    User hUser = (User) session.getAttribute("loginUser");
    Integer hRole = (hUser == null) ? null : hUser.getRole();
    Integer hIsAdmin = (hUser == null) ? null : hUser.getIsAdmin();
    boolean hIsStaff = (hRole != null && hRole == 2) || (hIsAdmin != null && hIsAdmin == 1);
    boolean hIsStudent = hRole != null && hRole == 3;
    boolean hIsPlainAdmin = hIsAdmin != null && hIsAdmin == 1;

    String hUserName = (hUser == null || hUser.getName() == null) ? "" : hUser.getName();

    // session 里的 stuNo / stuName 用 String.valueOf 兜底，避免类型强转异常
    Object hStuNoObj = session.getAttribute("stuNo");
    String hStuNo = hStuNoObj == null ? "" : String.valueOf(hStuNoObj);

    String hStudentWho = hUserName;
    if (hStudentWho.isEmpty()) {
        Object hStuNameObj = session.getAttribute("stuName");
        hStudentWho = hStuNameObj == null ? "" : String.valueOf(hStuNameObj);
    }
    if (hStuNo != null && !hStuNo.trim().isEmpty()) {
        hStudentWho = hStudentWho.isEmpty() ? hStuNo : hStudentWho + "（" + hStuNo + "）";
    }

    String hHomeUrl = hCtx + "/student_login.jsp";
    if (hUser != null && !hIsLoginPage) {
        if (hIsStaff) hHomeUrl = hCtx + (hIsPlainAdmin ? "/admin_main.jsp" : "/teacher_main.jsp");
        else if (hIsStudent) hHomeUrl = hCtx + "/student_main.jsp";
    }
%>
<nav class="navbar navbar-expand-lg navbar-dark fixed-top" style="z-index: 9999;">
    <div class="container">
        <a class="navbar-brand" href="<%= hHomeUrl %>">在线考试系统</a>

        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navMenu">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="navMenu">
            <ul class="navbar-nav ms-auto">

                <% if (hUser == null) { %>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_login.jsp">学生登录</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/teacher_login.jsp">教师登录</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/admin_login.jsp">管理员登录</a>
                </li>

                <% } else if (!hIsLoginPage && hIsStaff) { %>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hHomeUrl %>">主页</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/teacher_exam_list.jsp">考前管理</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/teacher_exam_monitor.jsp">考中管理</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/teacher_after_exam.jsp">考后管理</a>
                </li>
                <li class="nav-item">
                    <span class="nav-link nav-user"><%= hUserName.isEmpty() ? "教师" : hUserName %></span>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="#" onclick="return hdrLogout('<%= hCtx %><%= hIsPlainAdmin ? "/admin_login.jsp" : "/teacher_login.jsp" %>')">退出</a>
                </li>

                <% } else if (!hIsLoginPage && hIsStudent) { %>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_main.jsp">主页</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_list_exam.jsp">考试列表</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_notice.jsp">考试通知</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_submit_record.jsp">提交记录</a>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/student_score.jsp">查看成绩</a>
                </li>
                <li class="nav-item">
                    <span class="nav-link nav-user"><%= hStudentWho.isEmpty() ? "学生" : hStudentWho %></span>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="#" onclick="return hdrLogout('<%= hCtx %>/student_login.jsp')">退出</a>
                </li>

                <% } else if (!hIsLoginPage) { %>
                <li class="nav-item">
                    <span class="nav-link nav-user"><%= hUserName.isEmpty() ? "已登录" : hUserName %></span>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="#" onclick="return hdrLogout('<%= hCtx %>/student_login.jsp')">退出</a>
                </li>
                <% } %>

            </ul>
        </div>
    </div>
</nav>

<script>
    function hdrLogout(target) {
        fetch('<%= hCtx %>/api/logout', { method: 'POST' })
            .then(function () { location.href = target; })
            .catch(function () { location.href = target; });
        return false;
    }
</script>

<div class="container mt-4">
    <%
        Object msgObj = session.getAttribute("msg");
        Object msgTypeObj = session.getAttribute("msgType");
        String msg = msgObj == null ? null : String.valueOf(msgObj);
        String msgType = msgTypeObj == null ? "info" : String.valueOf(msgTypeObj);
        if (msg != null) {
    %>
    <div class="alert alert-<%=msgType%> alert-dismissible fade show">
        <%=msg%>
        <button class="btn-close" data-bs-dismiss="alert"></button>
    </div>
    <%
            session.removeAttribute("msg");
            session.removeAttribute("msgType");
        }
    %>
</div>
