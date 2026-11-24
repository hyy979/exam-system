<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();

    String stuName = (String) session.getAttribute("stuName");
    String stuId = (String) session.getAttribute("stuId");
    boolean logged = stuName != null && !stuName.trim().isEmpty()
            && stuId != null && !stuId.trim().isEmpty();
    String who = logged ? stuName + "（" + stuId + "）" : "未登录";

    List<Map<String, String>> examList = (List<Map<String, String>>) request.getAttribute("examList");
    if (examList == null) {
        examList = new ArrayList<>();
        String[][] demo = {
            {"1", "Python考试", "2026-11-17 09:00 ~ 11:00", "进行中"},
            {"2", "《工程项目》期末考试", "2026-12-24 14:00 ~ 16:00", "未开始"},
            {"3", "《工程项目》阶段测验", "2026-10-15 09:00 ~ 10:00", "已结束"}
        };
        for (String[] row : demo) {
            Map<String, String> m = new HashMap<>();
            m.put("id", row[0]);
            m.put("name", row[1]);
            m.put("time", row[2]);
            m.put("status", row[3]);
            examList.add(m);
        }
    }

    Map<String, String> currentExam = null;
    for (Map<String, String> e : examList) {
        if ("进行中".equals(e.get("status"))) {
            currentExam = e;
            break;
        }
    }

    List<Map<String, String>> notices = (List<Map<String, String>>) request.getAttribute("noticeList");
    if (notices == null) {
        notices = new ArrayList<>();
        String[][] demo = {
            {"请提前 15 分钟到达考场，考试期间请勿刷新页面。", "2026-11-15 10:00"},
            {"答案可多次上传，以最后一次提交的文件为准。", "2026-11-14 16:30"}
        };
        for (String[] n : demo) {
            Map<String, String> m = new HashMap<>();
            m.put("content", n[0]);
            m.put("date", n[1]);
            notices.add(m);
        }
    }

    List<Map<String, String>> submissions = (List<Map<String, String>>) request.getAttribute("submissionList");
    if (submissions == null) {
        submissions = new ArrayList<>();
    }
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        <%= currentExam != null ? currentExam.get("name") : "上机考试" %> 上机考试中…
        <div class="panel-note" style="margin-top:8px;">
            <b><%= who %></b>
            <%
                if (!logged) {
            %>
            &nbsp;· 请先到 <a href="<%= ctx %>/student_login.jsp" style="color:#5b63d3;">学生登录</a> 页面输入学号和姓名
            <%
                }
            %>
        </div>
    </div>
</div>

<%
    if (!logged) {
%>
<div class="panel">
    <div class="panel-title">请先登录</div>
    <div class="panel-note" style="margin-bottom:16px;">
        学生端页面需要登录后才能查看。请使用监考教师提供的学号和姓名登录。
    </div>
    <a class="btn-blue" href="<%= ctx %>/student_login.jsp">前往学生登录</a>
</div>
<%
    } else {
%>
<div class="panel">
    <div class="panel-title">我的考试</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th>考试名称</th>
                <th style="width:230px;">考试时间</th>
                <th style="width:110px;">状态</th>
                <th style="width:300px;">操作</th>
            </tr>
        </thead>
        <tbody>
        <%
            for (Map<String, String> e : examList) {
                String status = e.get("status");
                String cls = "进行中".equals(status) ? "st-running" : ("未开始".equals(status) ? "st-wait" : "st-ended");
        %>
            <tr>
                <td><%= e.get("name") %></td>
                <td><%= e.get("time") %></td>
                <td><span class="status-text <%= cls %>"><%= status %></span></td>
                <td>
                    <a class="btn-mini" href="student_notice.jsp?examId=<%= e.get("id") %>">查看通知</a>
                    <%
                        if ("进行中".equals(status)) {
                    %>
                    <a class="btn-mini ms-1" style="border-color:#4f6ef7;color:#4f6ef7;" href="student_answer.jsp?examId=<%= e.get("id") %>">进入考试</a>
                    <%
                        } else if ("未开始".equals(status)) {
                    %>
                    <span class="btn-mini ms-1" style="color:#9ca3af;border-color:#e5e7eb;">尚未开始</span>
                    <%
                        } else {
                    %>
                    <a class="btn-mini ms-1" href="student_submit_record.jsp?examId=<%= e.get("id") %>">查看成绩</a>
                    <%
                        }
                    %>
                </td>
            </tr>
        <%
            }
        %>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">考试列表由当前登录学生可参加的考试决定；点击「进入考试」前会进行 IP 绑定校验。</div>
</div>

<div class="panel">
    <div class="panel-title">已上传文件列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th>文件名</th>
                <th style="width:150px;">文件大小</th>
                <th style="width:220px;">上传时间</th>
            </tr>
        </thead>
        <tbody>
        <%
            if (submissions.isEmpty()) {
        %>
            <tr><td colspan="3"><div class="empty-tip">暂无已上传文件</div></td></tr>
        <%
            } else {
                for (Map<String, String> s : submissions) {
        %>
            <tr>
                <td><%= s.get("fileName") %></td>
                <td><%= s.get("size") %></td>
                <td><%= s.get("time") %></td>
            </tr>
        <%
                }
            }
        %>
        </tbody>
    </table>
</div>

<div class="panel">
    <div class="panel-title">考试通知</div>
    <%
        for (Map<String, String> n : notices) {
    %>
    <div class="panel-note">· <%= n.get("content") %> <span style="color:#9ca3af;">（<%= n.get("date") %>）</span></div>
    <%
        }
    %>
</div>

<%
    }
%>

<div style="margin-bottom:30px;">
    <a class="btn-plain" href="student_list_exam.jsp">查看考试列表</a>
    <a class="btn-plain ms-2" href="student_submit_record.jsp">查看提交</a>
</div>
