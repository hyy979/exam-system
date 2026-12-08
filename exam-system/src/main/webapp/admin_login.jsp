<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>管理员登录</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <script>
        var CTX = '${pageContext.request.contextPath}';
        function checkLogin() {
            var username = document.getElementById("username").value.trim();
            var password = document.getElementById("password").value.trim();
            if (username === "") { alert("请输入用户名"); return false; }
            if (password === "") { alert("请输入密码"); return false; }
            return true;
        }
        function doLogin() {
            if (!checkLogin()) return false;
            var body = new URLSearchParams();
            body.append("username", document.getElementById("username").value.trim());
            body.append("password", document.getElementById("password").value.trim());
            fetch(CTX + "/api/login", { method: "POST", body: body })
                .then(function (r) { return r.json(); })
                .then(function (res) {
                    if (res.code === 200 && res.data && res.data.role === 1) {
                        location.href = CTX + "/admin_main.jsp";
                    } else if (res.code === 200) {
                        alert("该账号不是管理员账号");
                    } else {
                        alert(res.msg || "登录失败");
                    }
                })
                .catch(function () { alert("网络异常，请稍后重试"); });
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
                <div class="card-header">管理员登录</div>
                <div class="card-body">
                    <form onsubmit="return doLogin()">
                        <div class="mb-3">
                            <label class="form-label">用户名</label>
                            <input type="text" class="form-control" id="username" name="username" placeholder="请输入用户名">
                        </div>
                        <div class="mb-3">
                            <label class="form-label">密码</label>
                            <input type="password" class="form-control" id="password" name="password" placeholder="请输入密码">
                        </div>
                        <button type="submit" class="btn btn-primary w-100">登录</button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>
<%@ include file="footer.jsp" %>
</body>
</html>
