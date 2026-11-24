<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    String examId = request.getParameter("examId");
    if (examId == null || examId.trim().isEmpty()) examId = "1";

    String examName = (String) request.getAttribute("examName");
    if (examName == null || examName.isEmpty()) examName = "Python考试";

    List<Map<String, String>> students = (List<Map<String, String>>) request.getAttribute("studentList");
    if (students == null) {
        students = new ArrayList<>();
    }
%>

<div class="page-title-bar">
    <div class="page-avatar">👨‍🏫</div>
    <div class="page-title">
        <%= examName %> · 学生名单
        <div class="sub">共 <%= students.size() %> 人 · 支持批量导入与单个添加</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">批量导入学生名单</div>
    <div class="field-row">
        <input type="file" id="importFile" accept=".xls,.xlsx,.csv"
               style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px;">
        <button type="button" class="btn-blue" onclick="importList()">上传</button>
        <span class="panel-note">支持 xls / xlsx / csv，表头为：学号、姓名、班级</span>
    </div>
</div>

<div class="panel">
    <div class="panel-title">单个添加学生</div>
    <div class="field-row">
        <label>学号</label>
        <input type="text" id="newNo" placeholder="请输入学号">
        <label>姓名</label>
        <input type="text" id="newName" placeholder="请输入姓名">
        <label>班级</label>
        <input type="text" id="newClass" placeholder="请输入班级">
        <button type="button" class="btn-blue" onclick="addStudent()">添加</button>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">学生名单</div>
    <table class="flat-table" id="studentTable">
        <thead>
            <tr>
                <th style="width:170px;">学号</th>
                <th style="width:140px;">姓名</th>
                <th>班级</th>
                <th style="width:120px;">操作</th>
            </tr>
        </thead>
        <tbody>
        <%
            if (students.isEmpty()) {
        %>
            <tr><td colspan="4"><div class="empty-tip">名单为空，请通过上方「批量导入学生名单」或「单个添加学生」添加</div></td></tr>
        <%
            }
            for (Map<String, String> s : students) {
        %>
            <tr>
                <td><%= s.get("studentNo") %></td>
                <td><%= s.get("name") %></td>
                <td><%= s.get("className") %></td>
                <td><a class="btn-mini btn-mini-danger" href="#" onclick="return removeStudent(this);">删除</a></td>
            </tr>
        <%
            }
        %>
        </tbody>
    </table>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="teacher_exam_list.jsp">返回考试列表</a>
    <a class="btn-plain ms-2" href="teacher_exam_edit.jsp?id=<%= examId %>">编辑考试信息</a>
</div>

<script>
    function importList() {
        var input = document.getElementById("importFile");
        if (!input.files || input.files.length === 0) {
            alert("请先选择学生名单文件");
            return;
        }
        alert("演示环境：已选择「" + input.files[0].name + "」，接入后端后由导入接口解析并写入名单");
        input.value = "";
    }

    function addStudent() {
        var no = document.getElementById("newNo").value.trim();
        var name = document.getElementById("newName").value.trim();
        var cls = document.getElementById("newClass").value.trim();
        if (!no || !name) {
            alert("学号和姓名不能为空");
            return;
        }
        var rows = document.querySelectorAll("#studentTable tbody tr");
        for (var i = 0; i < rows.length; i++) {
            if (rows[i].cells[0].innerText.trim() === no) {
                alert("该学号已在本场考试名单中");
                return;
            }
        }
        var tbody = document.querySelector("#studentTable tbody");
        var tr = document.createElement("tr");
        tr.innerHTML = "<td>" + no + "</td><td>" + name + "</td><td>" + (cls || "—")
            + "</td><td><a class='btn-mini btn-mini-danger' href='#' onclick='return removeStudent(this);'>删除</a></td>";
        tbody.appendChild(tr);
        document.getElementById("newNo").value = "";
        document.getElementById("newName").value = "";
        document.getElementById("newClass").value = "";
        alert("演示环境：已添加到名单，接入后端后由接口写入数据库");
    }

    function removeStudent(el) {
        if (!confirm("确定将该学生从本场考试名单中删除吗？")) {
            return false;
        }
        el.closest("tr").remove();
        return false;
    }
</script>
