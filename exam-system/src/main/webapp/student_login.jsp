<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User curUser = (User) session.getAttribute("loginUser");
    boolean loggedStudent = curUser != null && curUser.getRole() != null && curUser.getRole() == 3;
    String loggedName = loggedStudent && curUser.getName() != null ? curUser.getName() : "";
    String loggedNo = session.getAttribute("stuNo") == null ? "" : String.valueOf(session.getAttribute("stuNo"));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>学生登录</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <script>
        var CTX = '${pageContext.request.contextPath}';

        function checkLogin() {
            var stuId = document.getElementById("stuId").value.trim();
            var stuName = document.getElementById("stuName").value.trim();
            if (stuId === "") { showMsg("请输入学号"); return false; }
            if (stuName === "") { showMsg("请输入姓名"); return false; }
            return true;
        }

        function showMsg(text) {
            var box = document.getElementById("loginMsg");
            box.innerText = text;
            box.style.display = "block";
            var btn = document.getElementById("loginBtn");
            btn.disabled = false;
            btn.innerText = "登录";
        }

        function doLogin() {
            if (!checkLogin()) return false;
            var body = new URLSearchParams();
            body.append("studentNo", document.getElementById("stuId").value.trim());
            body.append("name", document.getElementById("stuName").value.trim());

            var btn = document.getElementById("loginBtn");
            btn.disabled = true;
            btn.innerText = "登录中…";
            document.getElementById("loginMsg").style.display = "none";

            fetch(CTX + '/api/student/login', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                body: body.toString(),
                credentials: 'same-origin'
            })
                .then(function (r) { return r.json(); })
                .then(function (res) {
                    if (res.code === 200) {
                        location.href = CTX + '/student_main.jsp';
                        return;
                    }
                    showMsg(res.msg || "登录失败，请检查学号与姓名");
                })
                .catch(function () { showMsg("网络异常，请稍后重试"); });
            return false;
        }
    </script>
</head>
<body>
<%@ include file="header.jsp" %>
<div class="container">
    <div class="row justify-content-center mt-5">
        <div class="col-md-5">
            <div class="card">
                <div class="card-header">学生登录</div>
                <div class="card-body">
                    <%
                        if (loggedStudent) {
                    %>
                    <div class="alert alert-info py-2" style="font-size:13.5px;">
                        已以 <b><%= loggedName %></b><%= loggedNo.isEmpty() ? "" : "（" + loggedNo + "）" %> 登录，
                        <a href="<%= request.getContextPath() %>/student_main.jsp">直接进入学生主页</a>。
                        重新登录不会解除数据库中已经绑定的考试 IP，换机请联系监考教师解绑。
                    </div>
                    <%
                        }
                    %>
                    <form onsubmit="return doLogin()">
                        <div class="mb-3">
                            <label class="form-label">学号</label>
                            <input type="text" class="form-control" id="stuId" name="stuId" placeholder="请输入学号" autocomplete="off">
                        </div>
                        <div class="mb-3">
                            <label class="form-label">姓名</label>
                            <input type="text" class="form-control" id="stuName" name="stuName" placeholder="请输入姓名" autocomplete="off">
                        </div>
                        <div id="loginMsg" class="alert alert-danger py-2" style="display:none; font-size:13.5px;"></div>
                        <button type="submit" class="btn btn-primary w-100" id="loginBtn">登录</button>
                    </form>
                    <div class="mt-3" style="font-size:12.5px; color:#6b7280;">
                        学生登录不需要密码，系统按学号与姓名核验，并在进入考试时绑定当前计算机 IP。
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>
<%@ include file="footer.jsp" %>
</body>
</html>
