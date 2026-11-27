<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%

    List<Map<String, String>> exams = new ArrayList<>();
    String[][] demo = {
        {"1", "2026 年秋季学期《工程项目》期中考试", "2026-11-20 09:00 ~ 11:00", "已发布", "120 分钟"},
        {"2", "2026 年秋季学期《工程项目》期末考试", "2027-01-08 14:00 ~ 16:00", "未开始", "120 分钟"},
        {"3", "2026 年秋季学期《工程项目》补考",     "2026-11-12 09:00 ~ 11:00", "进行中", "120 分钟"},
        {"4", "2026 年秋季学期《工程项目》模拟测试", "2026-10-30 15:00 ~ 16:00", "已结束", "60 分钟"}
    };
    for (String[] row : demo) {
        Map<String, String> m = new HashMap<>();
        m.put("id", row[0]);
        m.put("name", row[1]);
        m.put("time", row[2]);
        m.put("status", row[3]);
        m.put("duration", row[4]);
        exams.add(m);
    }
%>
<style>
    .page-head{ display:flex; justify-content:space-between; align-items:center; margin-bottom:22px; flex-wrap:wrap; gap:12px; }
    .page-head h2{ font-size:22px; font-weight:600; color:#1f2937; margin:0; }
    .page-head .sub{ font-size:13px; color:#9ca3af; margin-top:6px; }

    .list-card{ background:#fff; border-radius:18px; box-shadow:0 8px 28px rgba(102,126,234,.10); border:1px solid #eef0ff; overflow:hidden; }
    .list-tools{ padding:20px 28px; border-bottom:1px solid #f3f4f6; display:flex; justify-content:space-between; align-items:center; gap:16px; flex-wrap:wrap; }
    .search-box input{
        width:260px; border:1px solid #e5e7eb; border-radius:10px;
        padding:10px 14px; font-size:14px; background:#fafbff; outline:none;
    }
    .search-box input:focus{ border-color:#6366f1; background:#fff; box-shadow:0 0 0 4px rgba(99,102,241,.1); }

    .table thead th{
        background:#f7f8ff; color:#4b5563; font-weight:500; font-size:13.5px;
        border-bottom:1px solid #eef0ff; padding:14px 18px; white-space:nowrap;
    }
    .table tbody td{ padding:16px 18px; font-size:14px; border-bottom:1px solid #f6f7fb; vertical-align:middle; }
    .table tbody tr:hover{ background:#fafbff; }
    .table tbody tr:last-child td{ border-bottom:none; }

    .status-pill{ display:inline-block; padding:5px 14px; border-radius:20px; font-size:12.5px; font-weight:500; white-space:nowrap; }
    .st-published{ background:#e8f7ee; color:#0f9d58; }
    .st-running{ background:#eef0ff; color:#6366f1; }
    .st-wait{ background:#fff5e6; color:#d97706; }
    .st-ended{ background:#f3f4f6; color:#6b7280; }

    .btn-act{
        border-radius:8px; font-size:13px; padding:6px 16px; border:1px solid #e5e7eb;
        background:#fff; color:#4b5563; text-decoration:none; display:inline-block;
    }
    .btn-act:hover{ border-color:#6366f1; color:#6366f1; background:#f7f8ff; }
    .btn-act-danger:hover{ border-color:#ef4444; color:#ef4444; background:#fff5f5; }
</style>

<div class="page-head">
    <div>
        <h2>考试列表</h2>
        <div class="sub">共 <%= exams.size() %> 场考试 · 数据为静态演示，接入数据库后自动读取</div>
    </div>
    <a href="teacher_main.jsp" class="btn btn-outline-secondary btn-sm" style="padding:8px 18px;">返回工作台</a>
</div>

<div class="list-card">
    <div class="list-tools">
        <div class="search-box">
            <input type="text" placeholder="搜索考试名称..." onkeyup="filterTable(this.value)">
        </div>
        <a href="teacher_exam_edit.jsp" class="btn btn-primary btn-sm" style="padding:10px 22px;margin-top:0;">+ 新建考试</a>
    </div>

    <div class="table-responsive">
        <table class="table mb-0" id="examTable">
            <thead>
                <tr>
                    <th style="width:70px;">序号</th>
                    <th>考试名称</th>
                    <th style="width:210px;">考试时间</th>
                    <th style="width:100px;">时长</th>
                    <th style="width:120px;">状态</th>
                    <th style="width:170px;">操作</th>
                </tr>
            </thead>
            <tbody>
            <%
                for (Map<String, String> e : exams) {
                    String status = e.get("status");
                    String cls = "st-ended";
                    if ("已发布".equals(status)) cls = "st-published";
                    else if ("进行中".equals(status)) cls = "st-running";
                    else if ("未开始".equals(status)) cls = "st-wait";
            %>
                <tr>
                    <td class="text-muted"><%= e.get("id") %></td>
                    <td style="color:#1f2937;font-weight:500;"><%= e.get("name") %></td>
                    <td class="text-muted"><%= e.get("time") %></td>
                    <td class="text-muted"><%= e.get("duration") %></td>
                    <td style="white-space:nowrap;"><span class="status-pill <%= cls %>"><%= status %></span></td>
                    <td>
                        <a href="teacher_exam_edit.jsp?id=<%= e.get("id") %>" class="btn-act">编辑</a>
                        <a href="#" class="btn-act btn-act-danger ms-1"
                           onclick="return confirm('确定删除这场考试吗？');">删除</a>
                    </td>
                </tr>
            <% } %>
            </tbody>
        </table>
    </div>
</div>

<script>
    function filterTable(keyword) {
        var rows = document.querySelectorAll("#examTable tbody tr");
        var kw = keyword.trim().toLowerCase();
        rows.forEach(function (row) {
            var name = row.cells[1].innerText.toLowerCase();
            row.style.display = (!kw || name.indexOf(kw) > -1) ? "" : "none";
        });
    }
</script>
