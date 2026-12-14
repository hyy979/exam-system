<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>
<style>
    .score-input{
        width:88px; padding:5px 8px; border:1px solid #dcdfe6; border-radius:4px;
        font-size:13.5px; text-align:center; background:#fff;
    }
    .score-input:disabled{ background:#f5f6fa; color:#a8abb2; border-color:#e9ebf2; }
    .score-input.invalid{ border-color:#ef4444; background:#fef2f2; }
    .score-stat{ display:flex; gap:28px; margin-top:6px; }
    .score-stat div{ font-size:13.5px; color:#7b83a3; }
    .score-stat b{ color:#1f2937; font-size:17px; margin-right:4px; }
</style>

<div class="page-title-bar">
    <div class="page-avatar">📊</div>
    <div class="page-title">
        <span id="pageTitle">考后管理</span>
        <div class="sub">成绩录入与汇总 · 仅已结束的考试可录入</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">选择考试</div>
    <div class="field-row">
        <select id="examSelect" onchange="switchExam()"
                style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px; min-width:320px;"></select>
        <button type="button" class="btn-plain" onclick="refreshAll()">刷新</button>
        <span class="panel-note" id="examMeta"></span>
    </div>
</div>

<div class="panel">
    <div class="panel-title">
        <span id="listTitle">成绩名单</span>
        <div class="score-stat" id="scoreStat" style="display:none;">
            <div><b id="numTotal">0</b>应录人数</div>
            <div><b id="numSubmitted">0</b>已提交</div>
            <div><b id="numGraded">0</b>已批改</div>
        </div>
    </div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:150px;">学号</th>
                <th style="width:110px;">姓名</th>
                <th>班级</th>
                <th style="width:110px;">提交状态</th>
                <th style="width:120px;">成绩</th>
                <th style="width:110px;">批改状态</th>
            </tr>
        </thead>
        <tbody id="scoreBody">
            <tr><td colspan="6"><div class="empty-tip">正在加载…</div></td></tr>
        </tbody>
    </table>
    <div class="field-row" style="margin-top:16px;">
        <button type="button" class="btn-blue" id="saveBtn" onclick="saveScores()">批量保存成绩</button>
        <span class="panel-note" id="saveState">0~100，最多一位小数；未提交答卷的学生不可录入</span>
    </div>
</div>

<div class="panel">
    <div class="panel-title">其它考后操作</div>
    <div class="panel-note">下载答卷、导出提交信息、清理考试随 Issue #42 的后端接口就绪后接入，本页暂不提供入口。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/teacher_main.jsp">返回教师工作台</a>
</div>

<script>
var CTX = '<%= ctx %>';
var EXAM_ID = '';
var EXAMS = [];
var ROWS = [];
var STATUS_TEXT = { 0: '未开始', 1: '进行中', 2: '已结束', 3: '已清理' };

function escText(s) {
    var d = document.createElement('div');
    d.textContent = s == null ? '' : String(s);
    return d.innerHTML;
}

function apiGet(url) {
    return fetch(CTX + url, { credentials: 'same-origin' }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && res.code === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return res;
    });
}

function apiPost(url, body) {
    var opts = { method: 'POST', body: body, credentials: 'same-origin' };
    if (!(body instanceof FormData)) {
        opts.headers = { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' };
    }
    return fetch(CTX + url, opts).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && res.code === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return res;
    });
}

function fetchExams() {
    return apiGet('/api/exam/list').then(function (res) {
        var all = (res && res.data) || [];
        EXAMS = all.filter(function (e) { return e.status === 2 || e.status === 3; });
        var sel = document.getElementById('examSelect');
        sel.innerHTML = '';
        if (!EXAMS.length) {
            sel.innerHTML = '<option value="">暂无已结束的考试</option>';
            document.getElementById('scoreBody').innerHTML =
                '<tr><td colspan="6"><div class="empty-tip">只有已结束（或已清理）的考试才能录入成绩</div></td></tr>';
            document.getElementById('scoreStat').style.display = 'none';
            document.getElementById('saveBtn').disabled = true;
            return;
        }
        EXAMS.forEach(function (e) {
            var op = document.createElement('option');
            op.value = e.id;
            op.textContent = e.name + '（#' + e.id + ' · ' + (STATUS_TEXT[e.status] || '未知') + '）';
            sel.appendChild(op);
        });
        sel.value = String(EXAMS[0].id);
        EXAM_ID = sel.value;
    }).catch(function () { });
}

function switchExam() {
    EXAM_ID = document.getElementById('examSelect').value;
    refreshAll();
}

function refreshAll() {
    if (!EXAM_ID) return;
    renderMeta();
    loadScores();
}

function renderMeta() {
    var e = null;
    for (var i = 0; i < EXAMS.length; i++) {
        if (String(EXAMS[i].id) === String(EXAM_ID)) { e = EXAMS[i]; break; }
    }
    var meta = document.getElementById('examMeta');
    if (!e) { meta.innerText = ''; return; }
    var end = e.actualEndTime || e.startTime;
    meta.innerText = '状态：' + (STATUS_TEXT[e.status] || '未知') + (end ? (' · 时间：' + fmtTime(end)) : '');
}

function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').substring(0, 19);
}

function loadScores() {
    var tbody = document.getElementById('scoreBody');
    tbody.innerHTML = '<tr><td colspan="6"><div class="empty-tip">正在加载…</div></td></tr>';
    apiGet('/api/exam/scoreList?examId=' + encodeURIComponent(EXAM_ID)).then(function (res) {
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="6"><div class="empty-tip">' +
                escText(res && res.msg ? res.msg : '成绩名单加载失败') + '</div></td></tr>';
            document.getElementById('scoreStat').style.display = 'none';
            return;
        }
        ROWS = res.data || [];
        document.getElementById('listTitle').innerText = '成绩名单（' + (res.examName || '') + '）';
        document.getElementById('numTotal').innerText = res.total == null ? ROWS.length : res.total;
        document.getElementById('numSubmitted').innerText = res.submittedCount == null ? 0 : res.submittedCount;
        document.getElementById('numGraded').innerText = res.gradedCount == null ? 0 : res.gradedCount;
        document.getElementById('scoreStat').style.display = 'flex';
        document.getElementById('saveBtn').disabled = false;
        document.getElementById('pageTitle').innerText = res.examName || '考后管理';
        renderRows();
    }).catch(function () { });
}

function renderRows() {
    var tbody = document.getElementById('scoreBody');
    tbody.innerHTML = '';
    if (!ROWS.length) {
        var tr = document.createElement('tr');
        var td = document.createElement('td');
        td.colSpan = 6;
        td.innerHTML = '<div class="empty-tip">该场考试没有学生名单</div>';
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }
    ROWS.forEach(function (s) {
        var tr = document.createElement('tr');
        appendCell(tr, s.studentNo || '—');
        appendCell(tr, s.studentName || '—');
        appendCell(tr, s.className || '—');

        var tdSub = document.createElement('td');
        tdSub.innerHTML = s.submitted
            ? '<span class="status-text st-running">已提交</span>'
            : '<span class="status-text st-wait">未提交</span>';
        tr.appendChild(tdSub);

        var tdScore = document.createElement('td');
        tdScore.className = 'center';
        var input = document.createElement('input');
        input.type = 'text';
        input.className = 'score-input';
        input.value = s.score == null ? '' : s.score;
        input.disabled = !s.submitted;
        input.setAttribute('data-student-id', s.studentId);
        input.setAttribute('data-original', s.score == null ? '' : String(s.score));
        if (!s.submitted) {
            input.placeholder = '未提交';
        }
        input.oninput = function () { input.className = 'score-input'; };
        tdScore.appendChild(input);
        tr.appendChild(tdScore);

        var tdGraded = document.createElement('td');
        if (!s.submitted) {
            tdGraded.innerHTML = '<span style="color:#c0c4cc; font-size:13px;">未提交</span>';
        } else {
            tdGraded.innerHTML = s.graded
                ? '<span class="status-text st-ended">已批改</span>'
                : '<span class="status-text st-wait">未批改</span>';
        }
        tr.appendChild(tdGraded);
        tbody.appendChild(tr);
    });
}

function appendCell(tr, text) {
    var td = document.createElement('td');
    td.textContent = text;
    tr.appendChild(td);
}

function isValidScore(v) {
    if (!/^\d{1,3}(\.\d)?$/.test(v)) return false;
    var n = parseFloat(v);
    return n >= 0 && n <= 100;
}

function saveScores() {
    var inputs = document.querySelectorAll('#scoreBody .score-input');
    var payload = [];
    var badRow = 0;
    var badCount = 0;
    var changed = 0;

    Array.prototype.forEach.call(inputs, function (input) {
        input.className = 'score-input';
    });

    Array.prototype.forEach.call(inputs, function (input, idx) {
        if (input.disabled) return;
        var v = input.value.trim();
        if (v === '') return;
        if (!isValidScore(v)) {
            input.className = 'score-input invalid';
            if (!badRow) badRow = idx + 1;
            badCount++;
            return;
        }
        if (v !== input.getAttribute('data-original')) {
            changed++;
        }
        payload.push({ studentId: Number(input.getAttribute('data-student-id')), score: v });
    });

    var state = document.getElementById('saveState');
    if (badCount) {
        state.innerText = '有 ' + badCount + ' 处成绩不合法（第 ' + badRow + ' 行起），已标红，请先修正再保存';
        state.style.color = '#ef4444';
        return;
    }
    if (!payload.length) {
        state.innerText = '没有可保存的成绩，请先填写分数';
        state.style.color = '#f59e0b';
        return;
    }

    var btn = document.getElementById('saveBtn');
    btn.disabled = true;
    state.style.color = '#7b83a3';
    state.innerText = '正在保存 ' + payload.length + ' 条…';

    var body = new URLSearchParams();
    body.append('examId', EXAM_ID);
    body.append('scores', JSON.stringify(payload));

    apiPost('/api/exam/saveScores', body.toString()).then(function (res) {
        btn.disabled = false;
        if (!res || res.code !== 200) {
            state.innerText = res && res.msg ? res.msg : '保存失败';
            state.style.color = '#ef4444';
            return;
        }
        var d = res.data || {};
        state.innerText = '已保存 ' + (d.success == null ? payload.length : d.success) + ' 条成绩' +
            (d.failed && d.failed.length ? ('，失败 ' + d.failed.length + ' 条') : '');
        state.style.color = (d.failed && d.failed.length) ? '#f59e0b' : '#16a34a';
        loadScores();
    }).catch(function () { btn.disabled = false; });
}

fetchExams().then(function () { refreshAll(); });
</script>
