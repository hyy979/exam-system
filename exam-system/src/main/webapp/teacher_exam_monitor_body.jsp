<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>

<div class="page-title-bar">
    <div class="page-avatar">🖥️</div>
    <div class="page-title">
        考中管理
        <div class="sub">考中监控、强制交卷、延长考试时长 · 待监控接口就绪</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">功能开发中</div>
    <div class="panel-note">本页随 Issue #37（考中监控）接入真实数据，当前只提供入口，不展示任何演示数据。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/teacher_main.jsp">返回教师工作台</a>
</div>
