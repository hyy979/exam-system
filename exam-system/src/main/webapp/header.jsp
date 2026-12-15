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

    .navbar .nav-link{
        color: rgba(255, 255, 255, 0.85) !important;
        font-size: 15px;
        margin: 0 10px;
        transition: all 0.3s ease;
    }

    .navbar .nav-link:hover{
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
        font-weight: 500;
        transition: all 0.3s ease;
    }

    .btn-primary:not(.btn-sm){
        padding: 12px;
        font-size: 15px;
        letter-spacing: 1px;
        box-shadow: 0 4px 14px rgba(99, 102, 241, 0.3);
        margin-top: 8px;
    }

    .btn-primary:hover{
        color: #ffffff;
        background: var(--primary-gradient);
        transform: translateY(-1px);
        box-shadow: 0 6px 20px rgba(99, 102, 241, 0.4);
        filter: brightness(1.05);
    }

    .btn-primary.btn-sm:hover{
        box-shadow: 0 3px 10px rgba(99, 102, 241, 0.28);
    }

    .btn-primary:active{
        transform: translateY(0);
    }

    .btn-outline-primary{
        color: var(--primary-color);
        border: 1px solid var(--primary-color);
        background: #ffffff;
        border-radius: 10px;
        font-weight: 500;
        transition: all 0.3s ease;
    }

    .btn-outline-primary:hover{
        color: #ffffff;
        background: var(--primary-color);
        border-color: var(--primary-color);
    }

    .btn-sm{
        padding: 6px 14px;
        font-size: 13.5px;
        line-height: 1.5;
        border-radius: 8px;
        letter-spacing: 0;
        margin-top: 0;
    }

    .modal-content{
        border: none;
        border-radius: 14px;
        box-shadow: 0 16px 48px rgba(31, 41, 55, 0.18);
    }

    .modal-header{
        border-bottom: 1px solid #f1f2f7;
        padding: 16px 20px;
    }

    .modal-body{
        padding: 18px 20px 6px;
    }

    .modal-body .mb-3{
        margin-bottom: 14px !important;
    }

    .modal-footer{
        border-top: 1px solid #f1f2f7;
        padding: 14px 20px;
        gap: 10px;
    }

    .modal-footer .btn{
        min-width: 96px;
        padding: 8px 18px;
        font-size: 14px;
        line-height: 1.5;
        letter-spacing: 0;
        margin-top: 0;
        border-radius: 8px;
        box-shadow: none;
    }

    .modal-footer .btn-primary:hover{
        box-shadow: none;
    }

    .nav-tabs{
        border-bottom: 1px solid #e6e8f0;
    }

    .nav-tabs .nav-link{
        color: #55607a;
        font-size: 14.5px;
        margin: 0;
        padding: 10px 20px;
        border: none;
        border-bottom: 2px solid transparent;
        background: transparent;
        transform: none !important;
    }

    .nav-tabs .nav-link:hover{
        color: var(--primary-color);
        background: transparent;
    }

    .nav-tabs .nav-link.active{
        color: var(--primary-color) !important;
        font-weight: 600;
        background: transparent;
        border-bottom: 2px solid var(--primary-color);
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
                <% if (hIsPlainAdmin && hRole != null && hRole == 2) { %>
                <li class="nav-item">
                    <a class="nav-link" href="<%= hCtx %>/admin_main.jsp">管理后台</a>
                </li>
                <% } %>
                <li class="nav-item">
                    <span class="nav-link nav-user"><%= hUserName.isEmpty() ? "教师" : hUserName %></span>
                </li>
                <li class="nav-item">
                    <a class="nav-link" href="#" onclick="return showChangePwd()">修改密码</a>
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
                    <a class="nav-link" href="#" onclick="return showChangePwd()">修改密码</a>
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

<% if (hUser != null && !hIsLoginPage) { %>
<div class="modal fade" id="pwdModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h6 class="modal-title">修改密码</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="关闭"></button>
            </div>
            <div class="modal-body">
                <div class="mb-3">
                    <label class="form-label">原密码</label>
                    <input type="password" class="form-control form-control-sm" id="oldPwd" autocomplete="current-password">
                </div>
                <div class="mb-3">
                    <label class="form-label">新密码</label>
                    <input type="password" class="form-control form-control-sm" id="newPwd" placeholder="至少 6 位" autocomplete="new-password">
                </div>
                <div class="mb-1">
                    <label class="form-label">确认新密码</label>
                    <input type="password" class="form-control form-control-sm" id="newPwd2" autocomplete="new-password">
                </div>
                <div class="text-danger" id="pwdErr" style="font-size:13px; min-height:18px;"></div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-outline-primary" data-bs-dismiss="modal">取消</button>
                <button type="button" class="btn btn-primary" id="pwdSaveBtn" onclick="submitChangePwd()">确认修改</button>
            </div>
        </div>
    </div>
</div>
<% } %>

<script>
    function hdrLogout(target) {
        fetch('<%= hCtx %>/api/logout', { method: 'POST' })
            .then(function () { location.href = target; })
            .catch(function () { location.href = target; });
        return false;
    }

    var pwdModalObj = null;
    var PWD_LOGIN_URL = '<%= hIsStudent ? hCtx + "/student_login.jsp" : (hIsPlainAdmin ? hCtx + "/admin_login.jsp" : hCtx + "/teacher_login.jsp") %>';

    function showChangePwd() {
        var box = document.getElementById('pwdModal');
        if (!box) return false;
        document.getElementById('oldPwd').value = '';
        document.getElementById('newPwd').value = '';
        document.getElementById('newPwd2').value = '';
        document.getElementById('pwdErr').innerText = '';
        if (!pwdModalObj) pwdModalObj = new bootstrap.Modal(box);
        pwdModalObj.show();
        return false;
    }

    function submitChangePwd() {
        var oldPwd = document.getElementById('oldPwd').value.trim();
        var newPwd = document.getElementById('newPwd').value.trim();
        var newPwd2 = document.getElementById('newPwd2').value.trim();
        var errBox = document.getElementById('pwdErr');
        var btn = document.getElementById('pwdSaveBtn');

        if (!oldPwd) { errBox.innerText = '请填写原密码'; return; }
        if (newPwd.length < 6) { errBox.innerText = '新密码至少 6 位'; return; }
        if (newPwd !== newPwd2) { errBox.innerText = '两次输入的新密码不一致'; return; }
        if (newPwd === oldPwd) { errBox.innerText = '新密码不能与原密码相同'; return; }
        errBox.innerText = '';

        var body = new URLSearchParams();
        body.append('oldPassword', oldPwd);
        body.append('newPassword', newPwd);

        btn.disabled = true;
        fetch('<%= hCtx %>/api/updatePassword', {
            method: 'POST',
            credentials: 'same-origin',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: body.toString()
        }).then(function (r) {
            return r.json();
        }).then(function (res) {
            btn.disabled = false;
            if (res && res.code === 200) {
                alert(res.msg || '密码修改成功，请重新登录');
                location.href = PWD_LOGIN_URL;
                return;
            }
            if (res && res.code === 401) {
                location.href = PWD_LOGIN_URL;
                return;
            }
            errBox.innerText = res && res.msg ? res.msg : '修改失败';
        }).catch(function () {
            btn.disabled = false;
            errBox.innerText = '网络异常，请重试';
        });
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
