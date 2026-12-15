<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>

<div class="page-title-bar">
    <div class="page-avatar">📄</div>
    <div class="page-title">
        我的成绩
        <div class="sub">各场已结束考试的得分与批改状态</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">
        <span id="listTitle">成绩列表</span>
        <span class="panel-note" id="listNote"></span>
    </div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:220px;">考试名称</th>
                <th style="width:190px;">考试时间</th>
                <th style="width:100px;">成绩</th>
                <th style="width:110px;">状态</th>
            </tr>
        </thead>
        <tbody id="scoreBody">
            <tr><td colspan="4"><div class="empty-tip">正在加载…</div></td></tr>
        </tbody>
    </table>
</div>

<div class="panel">
    <div class="panel-title">说明</div>
    <div class="panel-note">只显示已结束（或已清理）的考试；成绩为「未批改」表示教师尚未录入分数，「未参加」表示本场没有你的提交记录。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/student_main.jsp">返回考试主页</a>
</div>

<script>
var CTX = '<%= ctx %>';

function escText(s) {
    var d = document.createElement('div');
    d.textContent = s == null ? '' : String(s);
    return d.innerHTML;
}

function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').substring(0, 16);
}

function loadScores() {
    var tbody = document.getElementById('scoreBody');
    fetch(CTX + '/api/student/myScores', { credentials: 'same-origin' }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/student_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && (res.code === 401 || res.code === 403)) {
            location.href = CTX + '/student_login.jsp';
            return;
        }
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="4"><div class="empty-tip">' +
                escText(res && res.msg ? res.msg : '成绩加载失败') + '</div></td></tr>';
            return;
        }
        var list = res.data || [];
        document.getElementById('listTitle').innerText = '成绩列表（' + list.length + ' 场）';
        if (res.studentNo) {
            document.getElementById('listNote').innerText = '学号：' + res.studentNo;
        }
        renderRows(list);
    }).catch(function () { });
}

function renderRows(list) {
    var tbody = document.getElementById('scoreBody');
    tbody.innerHTML = '';
    if (!list.length) {
        var tr = document.createElement('tr');
        var td = document.createElement('td');
        td.colSpan = 4;
        td.innerHTML = '<div class="empty-tip">暂无已结束考试的成绩</div>';
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }
    list.forEach(function (s) {
        var tr = document.createElement('tr');
        appendCell(tr, s.examName || ('#' + s.examId));
        appendCell(tr, fmtTime(s.actualEndTime || s.startTime));

        var tdScore = document.createElement('td');
        tdScore.className = 'center';
        if (s.graded) {
            tdScore.innerHTML = '<b style="color:#16a34a; font-size:16px;">' + escText(s.score) + '</b>';
        } else {
            tdScore.innerText = '—';
        }
        tr.appendChild(tdScore);

        var tdStatus = document.createElement('td');
        if (s.graded) {
            tdStatus.innerHTML = '<span class="status-text st-ended">已批改</span>';
        } else if (s.fileName) {
            tdStatus.innerHTML = '<span class="status-text st-wait">未批改</span>';
        } else {
            tdStatus.innerHTML = '<span class="status-text st-wait">未参加</span>';
        }
        tr.appendChild(tdStatus);
        tbody.appendChild(tr);
    });
}

function appendCell(tr, text) {
    var td = document.createElement('td');
    td.textContent = text;
    tr.appendChild(td);
}

loadScores();
</script>
