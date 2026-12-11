<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
    String examId = request.getParameter("examId");
    if (examId == null) examId = "";
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        <span id="examName">考试通知</span>
        <div class="sub">共 <span id="noticeCount">0</span> 条通知 · 每 10 秒自动刷新</div>
    </div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">通知内容</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:240px;">通知标题</th>
                <th>通知内容</th>
                <th style="width:180px;">发布时间</th>
            </tr>
        </thead>
        <tbody id="noticeBody">
            <tr><td colspan="3"><div class="empty-tip">正在加载通知…</div></td></tr>
        </tbody>
    </table>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
    <a class="btn-plain ms-2" href="student_list_exam.jsp">返回考试列表</a>
</div>

<script>
    var CTX = '<%= ctx %>';
    var EXAM_ID = '<%= examId %>';
    var noticeTimer = null;

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function fmtTime(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').substring(0, 16);
    }

    function empty(text) {
        document.getElementById('noticeBody').innerHTML =
            '<tr><td colspan="3"><div class="empty-tip">' + esc(text) + '</div></td></tr>';
        document.getElementById('noticeCount').innerText = '0';
    }

    function loadNotices() {
        fetch(CTX + '/api/notice/list?examId=' + encodeURIComponent(EXAM_ID), { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 404) {
                    if (noticeTimer) { clearInterval(noticeTimer); noticeTimer = null; }
                    empty('通知接口（/api/notice/list）尚未上线，后端合入后本页自动生效');
                    return null;
                }
                return r.json();
            })
            .then(function (res) {
                if (!res) return;
                if (res.code === 401 || res.code === 403) {
                    location.href = CTX + '/student_login.jsp';
                    return;
                }
                if (res.code !== 200) {
                    empty(res.msg || '通知加载失败');
                    return;
                }
                render(res.data || []);
            })
            .catch(function () { empty('通知加载失败，请稍后重试'); });
    }

    function render(list) {
        var tbody = document.getElementById('noticeBody');
        document.getElementById('noticeCount').innerText = list.length;
        if (!list.length) {
            tbody.innerHTML = '<tr><td colspan="3"><div class="empty-tip">该场考试暂无通知</div></td></tr>';
            return;
        }
        tbody.innerHTML = '';
        list.forEach(function (n) {
            var tr = document.createElement('tr');

            var tdTitle = document.createElement('td');
            tdTitle.textContent = '考试通知';
            tr.appendChild(tdTitle);

            var tdContent = document.createElement('td');
            tdContent.textContent = n.content == null ? '' : n.content;
            tr.appendChild(tdContent);

            var tdTime = document.createElement('td');
            tdTime.textContent = fmtTime(n.createTime);
            tr.appendChild(tdTime);

            tbody.appendChild(tr);
        });
    }

    if (!EXAM_ID) {
        empty('请从考试列表选择一场考试后查看通知');
    } else {
        loadNotices();
        noticeTimer = setInterval(loadNotices, 10000);
    }
</script>
