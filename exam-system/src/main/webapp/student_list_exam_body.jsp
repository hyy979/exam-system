<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        我的考试
        <div class="sub">共 <span id="examCount">0</span> 场可参加考试 · 进入考试前由后端进行 IP 绑定校验</div>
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
        <tbody id="examBody">
            <tr><td colspan="4"><div class="empty-tip">正在加载考试列表…</div></td></tr>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">状态为「进行中」时才能进入考试；同一学号只能在一台计算机上登录本场考试。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
</div>

<script>
    var CTX = '<%= ctx %>';

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function fmt(v) {
        if (!v) return '—';
        return esc(String(v).replace('T', ' ').substring(0, 16));
    }

    function statusText(s) {
        if (s === 0) return { text: '未开始', cls: 'st-wait' };
        if (s === 1) return { text: '进行中', cls: 'st-running' };
        if (s === 2) return { text: '已结束', cls: 'st-ended' };
        return { text: '已清理', cls: 'st-ended' };
    }

    function loadExams() {
        fetch(CTX + '/api/exam/list')
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 401) { location.href = CTX + '/student_login.jsp'; return; }
                if (res.code !== 200) { alert(res.msg || '考试列表加载失败'); return; }
                render(res.data || []);
            })
            .catch(function () { alert('考试列表加载失败，请稍后重试'); });
    }

    function render(list) {
        var tbody = document.getElementById('examBody');
        document.getElementById('examCount').innerText = list.length;
        if (list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="4"><div class="empty-tip">暂无考试，请联系任课教师确认名单</div></td></tr>';
            return;
        }
        tbody.innerHTML = '';
        list.forEach(function (e) {
            var st = statusText(e.status);
            var tr = document.createElement('tr');

            var tdName = document.createElement('td');
            tdName.textContent = e.name;
            tr.appendChild(tdName);

            var tdTime = document.createElement('td');
            tdTime.innerHTML = fmt(e.startTime);
            tr.appendChild(tdTime);

            var tdStatus = document.createElement('td');
            tdStatus.innerHTML = '<span class="status-text ' + st.cls + '">' + st.text + '</span>';
            tr.appendChild(tdStatus);

            var tdOps = document.createElement('td');
            var ops = '<a class="btn-mini" href="' + CTX + '/student_notice.jsp?examId=' + e.id + '">查看通知</a>';
            if (e.status === 1) {
                ops += ' <a class="btn-mini ms-1" style="border-color:#4f6ef7;color:#4f6ef7;" href="' + CTX + '/student_answer.jsp?examId=' + e.id + '">进入考试</a>';
            } else if (e.status === 0) {
                ops += ' <span class="btn-mini ms-1" style="color:#9ca3af;border-color:#e5e7eb;cursor:not-allowed;">尚未开始</span>';
            } else {
                ops += ' <a class="btn-mini ms-1" href="' + CTX + '/student_submit_record.jsp?examId=' + e.id + '">查看成绩</a>';
            }
            tdOps.innerHTML = ops;
            tr.appendChild(tdOps);

            tbody.appendChild(tr);
        });
    }

    loadExams();
</script>
