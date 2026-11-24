<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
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
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        我的考试
        <div class="sub">共 <%= examList.size() %> 场可参加考试 · 进入考试前由后端进行 IP 绑定校验</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">考试列表</div>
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
            if (examList.isEmpty()) {
        %>
            <tr><td colspan="4"><div class="empty-tip">暂无考试，请联系任课教师确认名单</div></td></tr>
        <%
            } else {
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
                    <span class="btn-mini ms-1" style="color:#9ca3af;border-color:#e5e7eb;cursor:not-allowed;">尚未开始</span>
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
            }
        %>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">状态为「进行中」时才能进入考试；同一学号只能在一台计算机上登录本场考试。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
</div>
