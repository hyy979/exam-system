<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    List<Map<String, String>> noticeList = (List<Map<String, String>>) request.getAttribute("noticeList");
    if (noticeList == null) {
        noticeList = new ArrayList<>();
        String[][] demo = {
            {"关于考试考场安排的通知", "请提前 15 分钟到达考场，携带学生证，按监考教师指定座位入座。", "2026-11-15 10:00"},
            {"试卷下载与答案上传说明", "进入考场后下载试卷在本地作答，答题完成后回到学生主页上传答案文件，可多次上传，以最后一次提交为准。", "2026-11-14 16:30"}
        };
        for (String[] n : demo) {
            Map<String, String> m = new HashMap<>();
            m.put("title", n[0]);
            m.put("content", n[1]);
            m.put("date", n[2]);
            noticeList.add(m);
        }
    }

    String examName = (String) request.getAttribute("examName");
    if (examName == null || examName.isEmpty()) examName = "Python考试";
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        考试通知
        <div class="sub"><%= examName %> · 共 <%= noticeList.size() %> 条通知</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">通知内容</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:280px;">通知标题</th>
                <th>通知内容</th>
                <th style="width:180px;">发布时间</th>
            </tr>
        </thead>
        <tbody>
        <%
            if (noticeList.isEmpty()) {
        %>
            <tr><td colspan="3"><div class="empty-tip">该场考试暂无通知</div></td></tr>
        <%
            } else {
                for (Map<String, String> n : noticeList) {
                    String title = n.get("title") != null ? n.get("title") : "考试通知";
        %>
            <tr>
                <td><%= title %></td>
                <td><%= n.get("content") %></td>
                <td><%= n.get("date") %></td>
            </tr>
        <%
                }
            }
        %>
        </tbody>
    </table>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
    <a class="btn-plain ms-2" href="student_list_exam.jsp">返回考试列表</a>
</div>
