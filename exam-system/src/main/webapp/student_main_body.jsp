<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ page import="com.henu.exam.entity.User" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
    User homeUser = (User) session.getAttribute("loginUser");
    String homeName = (homeUser == null || homeUser.getName() == null) ? "同学" : homeUser.getName();
    String homeNo = session.getAttribute("stuNo") == null ? "" : String.valueOf(session.getAttribute("stuNo"));
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        学生考试主页
        <div class="sub"><%= homeName %><%= homeNo.isEmpty() ? "" : "（" + homeNo + "）" %> · 考试期间请勿关闭浏览器</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">操作流程</div>
    <div class="panel-note" style="line-height:2;">
        1、在「我的考试」中找到状态为进行中的考试，点击「进入考试」，系统会校验名单并绑定本机 IP。<br>
        2、进入答题页后下载试卷，在本地完成作答。<br>
        3、回到答题页上传答案文件，可多次上传，以最后一次提交为准；考试结束后无法再提交。
    </div>
</div>

<div class="row g-3">
    <div class="col-md-6 col-lg-3">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">我的考试</div>
            <div class="panel-note" style="margin-bottom:14px;">查看可参加的考试并进入考场</div>
            <a class="btn-blue" href="<%= ctx %>/student_list_exam.jsp">查看考试列表</a>
        </div>
    </div>
    <div class="col-md-6 col-lg-3">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">提交记录</div>
            <div class="panel-note" style="margin-bottom:14px;">查看本人在各场考试提交的文件</div>
            <a class="btn-blue" href="<%= ctx %>/student_submit_record.jsp">查看提交记录</a>
        </div>
    </div>
    <div class="col-md-6 col-lg-3">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">我的成绩</div>
            <div class="panel-note" style="margin-bottom:14px;">查看已结束考试的成绩公布情况</div>
            <a class="btn-blue" href="<%= ctx %>/student_score.jsp">查看成绩</a>
        </div>
    </div>
    <div class="col-md-6 col-lg-3">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">考试通知</div>
            <div class="panel-note" style="margin-bottom:14px;">查看监考教师发布的考试通知</div>
            <a class="btn-blue" href="<%= ctx %>/student_list_exam.jsp">选择考试查看</a>
        </div>
    </div>
</div>

<div class="panel" style="margin-top:24px;">
    <div class="panel-title">登录与 IP 绑定说明</div>
    <div class="panel-note" style="line-height:2;">
        学生登录只校验学号与姓名，不需要密码。为防止代考，进入考试时会把本机 IP 与学号绑定：<br>
        同一个学号只能在一台计算机上进入考试，同一台计算机同一场考试也只能登录一个学生。<br>
        如遇计算机故障需要换机，请联系监考教师解除锁定后再进入。
    </div>
</div>
