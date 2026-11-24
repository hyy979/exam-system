<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    List<Map<String, String>> exams = new ArrayList<>();
    String[][] demo = {
        {"1", "Python考试", "2026-11-17 09:00:00", "1", "1", "1", "0"},
        {"2", "C#上机考试", "2026-11-20 15:50:21", "0", "0", "0", "0"},
        {"3", "Java上机考试", "2026-10-30 14:50:35", "1", "1", "0", "1"}
    };
    for (String[] row : demo) {
        Map<String, String> m = new HashMap<>();
        m.put("id", row[0]);
        m.put("name", row[1]);
        m.put("time", row[2]);
        m.put("paper", row[3]);
        m.put("autoStart", row[4]);
        m.put("running", row[5]);
        m.put("ended", row[6]);
        exams.add(m);
    }
%>

<div class="page-title-bar" style="justify-content:space-between;">
    <div style="display:flex; align-items:center; gap:18px;">
        <div class="page-avatar">👨‍🏫</div>
        <div class="page-title">
            上机考试管理
            <div class="sub">共 <%= exams.size() %> 场考试 · 可新建、编辑、开启、结束、删除考试</div>
        </div>
    </div>
    <a class="btn-blue" href="teacher_exam_edit.jsp">新建考试</a>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">考试列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:230px;">考试名称</th>
                <th style="width:190px;">考试时间</th>
                <th style="width:110px;">创建人</th>
                <th class="center" style="width:100px;">上传试卷</th>
                <th class="center" style="width:100px;">自动开始</th>
                <th class="center" style="width:90px;">进行中</th>
                <th class="center" style="width:90px;">已结束</th>
                <th style="width:340px;">操作</th>
            </tr>
        </thead>
        <tbody>
        <%
            for (Map<String, String> e : exams) {
                boolean running = "1".equals(e.get("running"));
        %>
            <tr>
                <td><%= e.get("name") %></td>
                <td><%= e.get("time") %></td>
                <td><%= e.get("creator") != null ? e.get("creator") : "—" %></td>
                <td class="center"><%= "1".equals(e.get("paper")) ? "<span class='check'>✓</span>" : "" %></td>
                <td class="center"><%= "1".equals(e.get("autoStart")) ? "<span class='check'>✓</span>" : "" %></td>
                <td class="center"><%= running ? "<span class='check'>✓</span>" : "" %></td>
                <td class="center"><%= "1".equals(e.get("ended")) ? "<span class='check'>✓</span>" : "" %></td>
                <td>
                    <a class="btn-mini" href="teacher_student_list.jsp?examId=<%= e.get("id") %>">学生名单</a>
                    <a class="btn-mini ms-1" href="teacher_exam_edit.jsp?id=<%= e.get("id") %>">编辑</a>
                    <%
                        if (!running) {
                    %>
                    <a class="btn-mini ms-1" href="#" onclick="return startExam('<%= e.get("name") %>');">开启</a>
                    <%
                        } else {
                    %>
                    <a class="btn-mini ms-1" href="#" onclick="return endExam('<%= e.get("name") %>');">结束</a>
                    <%
                        }
                    %>
                    <a class="btn-mini btn-mini-danger ms-1" href="#" onclick="return delExam('<%= e.get("name") %>');">删除</a>
                </td>
            </tr>
        <%
            }
        %>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">操作说明：开启后学生可进入答题，结束后学生不能继续提交，删除需要二次确认。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="teacher_main.jsp">返回教师工作台</a>
</div>

<script>
    function startExam(name) {
        if (!confirm("确定开启考试「" + name + "」吗？开启后学生即可进入答题。")) {
            return false;
        }
        alert("演示环境：开启考试由后端接口处理，接入后状态刷新为「进行中」");
        return false;
    }

    function endExam(name) {
        if (!confirm("确定结束考试「" + name + "」吗？结束后学生不能继续提交答案。")) {
            return false;
        }
        alert("演示环境：结束考试由后端接口处理，接入后状态刷新为「已结束」");
        return false;
    }

    function delExam(name) {
        if (!confirm("确定删除考试「" + name + "」吗？删除后不可恢复。")) {
            return false;
        }
        alert("演示环境：删除考试由后端接口处理");
        return false;
    }
</script>
