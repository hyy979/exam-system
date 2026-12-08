<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>

<div class="page-title-bar">
    <div class="page-avatar">📄</div>
    <div class="page-title">
        我的成绩
        <div class="sub">各场考试得分与试卷批改结果 · 待成绩接口就绪</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">功能开发中</div>
    <div class="panel-note">本页随 Issue #55（成绩录入与学生成绩查询）接入真实数据，当前只提供入口，不展示任何演示数据。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/student_main.jsp">返回考试主页</a>
</div>
