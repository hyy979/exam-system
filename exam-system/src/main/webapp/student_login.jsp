<%@ page contentType="text/html;charset=UTF-8" language="java" %>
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
            if (stuId === "") { alert("请输入学号"); return false; }
            if (stuName === "") { alert("请输入姓名"); return false; }
            return true;
        }
        function doLogin() {
            if (!checkLogin()) return false;
            alert("学生登录接口待接入，暂时无法登录");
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
                    <form onsubmit="return doLogin()">
                        <div class="mb-3">
                            <label class="form-label">学号</label>
                            <input type="text" class="form-control" id="stuId" name="stuId" placeholder="请输入学号">
                        </div>
                        <div class="mb-3">
                            <label class="form-label">姓名</label>
                            <input type="text" class="form-control" id="stuName" name="stuName" placeholder="请输入姓名">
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
