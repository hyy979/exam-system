<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    List<Map<String, String>> recordList = (List<Map<String, String>>) request.getAttribute("recordList");
    if (recordList == null) {
        recordList = new ArrayList<>();
    }
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        查看提交
        <div class="sub">共 <%= recordList.size() %> 条提交记录 · 成绩由教师在考试结束后录入</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">已上传文件列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th>考试名称</th>
                <th>文件名</th>
                <th style="width:120px;">文件大小</th>
                <th style="width:190px;">上传时间</th>
                <th style="width:100px;">成绩</th>
            </tr>
        </thead>
        <tbody>
        <%
            if (recordList.isEmpty()) {
        %>
            <tr><td colspan="5"><div class="empty-tip">暂无提交记录</div></td></tr>
        <%
            } else {
                for (Map<String, String> r : recordList) {
        %>
            <tr>
                <td><%= r.get("examName") %></td>
                <td><%= r.get("fileName") %></td>
                <td><%= r.get("size") %></td>
                <td><%= r.get("time") %></td>
                <td><%= r.get("score") %></td>
            </tr>
        <%
                }
            }
        %>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">教师尚未录入成绩的考试显示「未公布」。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
</div>
