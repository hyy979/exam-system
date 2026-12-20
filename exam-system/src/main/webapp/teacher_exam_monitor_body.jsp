<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>
<style>
    .stat-grid{ display:grid; grid-template-columns:repeat(5, 1fr); gap:14px; margin-bottom:18px; }
    .stat-card{
        background:#fff; border:1px solid #eef0ff; border-radius:14px;
        padding:18px 16px; cursor:pointer; transition:all .2s ease;
        box-shadow:0 6px 18px rgba(102,126,234,.08); text-align:center;
    }
    .stat-card:hover{ transform:translateY(-2px); box-shadow:0 12px 26px rgba(102,126,234,.16); }
    .stat-card.active{ border-color:#6366f1; box-shadow:0 0 0 3px rgba(99,102,241,.14); }
    .stat-num{ font-size:26px; font-weight:600; line-height:1.2; color:#1f2937; }
    .stat-label{ font-size:13px; color:#7b83a3; margin-top:6px; }
    .stat-card.active .stat-num{ color:#6366f1; }
</style>

<div class="page-title-bar">
    <div class="page-avatar">🖥️</div>
    <div class="page-title">
        <span id="pageTitle">考中管理</span>
        <div class="sub" id="pageSub">选择考试后查看考中数据</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">选择考试</div>
    <div class="field-row">
        <select id="examSelect" onchange="switchExam()"
                style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px; min-width:300px;"></select>
        <button type="button" class="btn-plain" onclick="refreshAll()">刷新</button>
        <button type="button" class="btn-blue" id="endBtn" onclick="endExam()" style="display:none;">结束考试</button>
        <span class="panel-note" id="examMeta"></span>
    </div>
</div>

<div class="panel">
    <div class="panel-title">考场通知</div>
    <div class="field-row" id="noticeForm" style="display:none;">
        <input id="noticeInput" type="text" maxlength="500" placeholder="输入考场通知，500 字以内"
               style="flex:1;border:1px solid #dcdfe6;border-radius:4px;padding:7px 10px;font-size:13.5px;">
        <button type="button" class="btn-blue" onclick="publishNotice()">发布通知</button>
        <span class="panel-note">仅进行中的考试可发布，学生端 10 秒内可见</span>
    </div>
    <table class="flat-table" style="margin-top:12px;">
        <thead>
        <tr>
            <th>通知内容</th>
            <th style="width:180px;">发布时间</th>
            <th style="width:120px;">发布人</th>
            <th style="width:90px;">操作</th>
        </tr>
        </thead>
        <tbody id="noticeBody">
        <tr><td colspan="4"><div class="empty-tip">加载中…</div></td></tr>
        </tbody>
    </table>
</div>

<div class="stat-grid" id="statGrid">
    <div class="stat-card" data-filter="all">
        <div class="stat-num" id="numShould">—</div>
        <div class="stat-label">应考</div>
    </div>
    <div class="stat-card" data-filter="login">
        <div class="stat-num" id="numLogin">—</div>
        <div class="stat-label">已登录</div>
    </div>
    <div class="stat-card" data-filter="nologin">
        <div class="stat-num" id="numNoLogin">—</div>
        <div class="stat-label">未登录（缺考）</div>
    </div>
    <div class="stat-card" data-filter="submitted">
        <div class="stat-num" id="numSubmitted">—</div>
        <div class="stat-label">已提交</div>
    </div>
    <div class="stat-card" data-filter="unsubmitted">
        <div class="stat-num" id="numUnsubmit">—</div>
        <div class="stat-label">未提交</div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">
        <span id="listTitle">学生名单</span>
        <div class="field-row" id="absentTools" style="display:none; margin-top:10px;">
            <button type="button" class="btn-plain" onclick="copyAbsent()">复制缺考名单</button>
            <button type="button" class="btn-plain" onclick="exportAbsent()">导出缺考名单</button>
            <span class="panel-note">格式：学号,姓名,班级（一行一个）</span>
        </div>
    </div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:150px;">学号</th>
                <th style="width:110px;">姓名</th>
                <th>班级</th>
                <th style="width:150px;">登录 IP</th>
                <th style="width:160px;">登录时间</th>
                <th style="width:110px;">提交状态</th>
                <th style="width:160px;">最后提交时间</th>
                <th style="width:110px;">操作</th>
            </tr>
        </thead>
        <tbody id="monitorBody">
            <tr><td colspan="8"><div class="empty-tip">正在加载…</div></td></tr>
        </tbody>
    </table>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/teacher_main.jsp">返回教师工作台</a>
</div>

<script>
var CTX = '<%= ctx %>';
var EXAM_ID = '';
var CURRENT_FILTER = 'all';
var EXAMS = [];
var CURRENT_EXAM = null;
var LAST_LIST = [];
var EXAM_STATUS = null;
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

function initQueryExamId() {
    var qs = new URLSearchParams(location.search);
    var v = (qs.get('examId') || '').trim();
    if (!/^\d+$/.test(v)) return '';
    return v;
}

function loadExams() {
    return apiGet('/api/exam/list').then(function (res) {
        EXAMS = (res && res.data) || [];
        var sel = document.getElementById('examSelect');
        sel.innerHTML = '';
        if (!EXAMS.length) {
            sel.innerHTML = '<option value="">暂无可管理的考试</option>';
            document.getElementById('monitorBody').innerHTML =
                '<tr><td colspan="8"><div class="empty-tip">暂无考试，请先在考试列表新增</div></td></tr>';
            return;
        }
        EXAMS.forEach(function (e) {
            var op = document.createElement('option');
            op.value = e.id;
            op.textContent = e.name + '（#' + e.id + ' · ' + (STATUS_TEXT[e.status] || '未知') + '）';
            sel.appendChild(op);
        });
        var wanted = initQueryExamId();
        if (!wanted) {
            var running = EXAMS.filter(function (e) { return e.status === 1; })[0];
            wanted = running ? String(running.id) : String(EXAMS[0].id);
        }
        sel.value = wanted;
        if (!sel.value) sel.value = String(EXAMS[0].id);
        EXAM_ID = sel.value;
    }).catch(function () { });
}

function switchExam() {
    var sel = document.getElementById('examSelect');
    EXAM_ID = sel.value;
    CURRENT_FILTER = 'all';
    CURRENT_EXAM = null;
    refreshAll();
}

function refreshAll() {
    if (!EXAM_ID) return;
    CURRENT_EXAM = findExam(EXAM_ID);
    renderMeta();
    loadStats();
    loadList();
}

function loadStats() {
    apiGet('/api/exam/statistics?examId=' + encodeURIComponent(EXAM_ID)).then(function (res) {
        if (!res || res.code !== 200) {
            document.getElementById('examMeta').innerText = (res && res.msg) ? res.msg : '统计加载失败';
            return;
        }
        document.getElementById('numShould').innerText = res.shouldCount == null ? '—' : res.shouldCount;
        document.getElementById('numLogin').innerText = res.loggedInCount == null ? '—' : res.loggedInCount;
        document.getElementById('numNoLogin').innerText = res.notLoginCount == null ? '—' : res.notLoginCount;
        document.getElementById('numSubmitted').innerText = res.submittedCount == null ? '—' : res.submittedCount;
        document.getElementById('numUnsubmit').innerText = res.notSubmitCount == null ? '—' : res.notSubmitCount;
        document.getElementById('pageTitle').innerText = (res.examName || '考中管理');
        document.getElementById('pageSub').innerText = '考中监控 · 当前状态：' + (STATUS_TEXT[res.examStatus] || '未知');
        EXAM_STATUS = res.examStatus;
        var endBtn = document.getElementById('endBtn');
        endBtn.style.display = (res.examStatus === 1) ? 'inline-block' : 'none';
        loadNotices();
    }).catch(function () { });
}

function setFilter(filter) {
    CURRENT_FILTER = filter;
    Array.prototype.forEach.call(document.querySelectorAll('.stat-card'), function (c) {
        c.className = 'stat-card' + (c.getAttribute('data-filter') === filter ? ' active' : '');
    });
    loadList();
}

function loadList() {
    if (!EXAM_ID) return;
    var tbody = document.getElementById('monitorBody');
    tbody.innerHTML = '<tr><td colspan="8"><div class="empty-tip">正在加载…</div></td></tr>';
    apiGet('/api/exam/monitor?examId=' + encodeURIComponent(EXAM_ID) + '&filter=' + encodeURIComponent(CURRENT_FILTER))
        .then(function (res) {
            if (!res || res.code !== 200) {
                tbody.innerHTML = '<tr><td colspan="8"><div class="empty-tip">' + escText(res && res.msg ? res.msg : '名单加载失败') + '</div></td></tr>';
                return;
            }
            LAST_LIST = res.data || [];
            EXAM_STATUS = res.examStatus;
            document.getElementById('listTitle').innerText = filterTitle(CURRENT_FILTER) + '（' + LAST_LIST.length + ' 人）';
            document.getElementById('absentTools').style.display = (CURRENT_FILTER === 'nologin') ? 'flex' : 'none';
            renderRows(LAST_LIST);
        }).catch(function () { });
}

function filterTitle(f) {
    if (f === 'login') return '已登录学生';
    if (f === 'nologin') return '未登录（缺考）学生';
    if (f === 'submitted') return '已提交学生';
    if (f === 'unsubmitted') return '未提交学生';
    return '全部学生';
}

function findExam(id) {
    for (var i = 0; i < EXAMS.length; i++) {
        if (String(EXAMS[i].id) === String(id)) return EXAMS[i];
    }
    return null;
}

function renderMeta() {
    var meta = document.getElementById('examMeta');
    if (!CURRENT_EXAM) { meta.innerText = ''; return; }
    var s = STATUS_TEXT[CURRENT_EXAM.status] || '未知';
    var dur = CURRENT_EXAM.duration ? (' · 时长 ' + CURRENT_EXAM.duration + ' 分钟') : '';
    var actual = CURRENT_EXAM.actualStartTime;
        var plan = CURRENT_EXAM.startTime;
        var startPart = '';
        if (Number(CURRENT_EXAM.status) === 0) {
            startPart = plan ? (' · 计划开启：' + fmtTime(plan)) : '';
        } else if (actual) {
            startPart = ' · 实际开启：' + fmtTime(actual);
        } else if (plan) {
            startPart = ' · 计划开启：' + fmtTime(plan);
        }
        var creator = CURRENT_EXAM.creatorName ? (' · 创建者：' + CURRENT_EXAM.creatorName) : '';
        meta.innerText = '状态：' + s + dur + startPart + creator;
}

function fmtTime(v) {
    if (!v) return '—';
    return String(v).replace('T', ' ').substring(0, 19);
}

function renderRows(list) {
    var tbody = document.getElementById('monitorBody');
    tbody.innerHTML = '';
    if (!list.length) {
        var tr = document.createElement('tr');
        var td = document.createElement('td');
        td.colSpan = 8;
        td.innerHTML = '<div class="empty-tip">没有符合条件的学生</div>';
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }
    list.forEach(function (s) {
        var tr = document.createElement('tr');
        appendCell(tr, s.studentNo || '—');
        appendCell(tr, s.studentName || '—');
        appendCell(tr, s.className || '—');
        appendCell(tr, s.loggedIn ? (s.ipAddress || '—') : '—');
        appendCell(tr, s.loggedIn ? fmtTime(s.loginTime) : '—');
        var tdSub = document.createElement('td');
        tdSub.innerHTML = s.submitted
            ? '<span class="status-text st-running">已提交</span>'
            : '<span class="status-text st-wait">未提交</span>';
        tr.appendChild(tdSub);
        appendCell(tr, s.submitted ? fmtTime(s.submitTime) : '—');
        var tdOp = document.createElement('td');
        if (!s.loggedIn) {
            tdOp.innerHTML = '<span style="color:#c0c4cc; font-size:13px;">未登录</span>';
        } else if (EXAM_STATUS !== 1) {
            tdOp.innerHTML = '<span style="color:#c0c4cc; font-size:13px;">考试已结束</span>';
        } else {
            var a = document.createElement('a');
            a.className = 'btn-mini btn-mini-danger';
            a.href = '#';
            a.textContent = '解除锁定';
            a.onclick = function () { return unbind(s.studentId, s.studentNo, s.studentName); };
            tdOp.appendChild(a);
        }
        tr.appendChild(tdOp);
        tbody.appendChild(tr);
    });
}

function appendCell(tr, text) {
    var td = document.createElement('td');
    td.textContent = text;
    tr.appendChild(td);
}

function unbind(studentId, no, name) {
    if (EXAM_STATUS !== 1) {
        alert('考试已结束，不能再解除锁定');
        return false;
    }
    if (!confirm('确定解除「' + no + ' ' + name + '」的 IP 锁定吗？解除后该学生可在其他机器重新登录。')) {
        return false;
    }
    apiGet('/api/exam/unbindStudent?examId=' + encodeURIComponent(EXAM_ID) + '&studentId=' + encodeURIComponent(studentId))
        .then(function (res) {
            alert(res && res.msg ? res.msg : (res && res.code === 200 ? '已解除锁定' : '解除失败'));
            refreshAll();
        }).catch(function () { });
    return false;
}

function endExam() {
    if (!confirm('确定结束本场考试吗？结束后学生将无法继续提交。')) {
        return false;
    }
    fetch(CTX + '/api/exam/end?id=' + encodeURIComponent(EXAM_ID), {
        method: 'POST', credentials: 'same-origin'
    }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && res.code === 403) {
            location.href = CTX + '/teacher_login.jsp';
            return;
        }
        alert(res && res.msg ? res.msg : '操作完成');
        if (res && res.code === 200) {
            loadExams().then(refreshAll);
        }
    }).catch(function () { });
    return false;
}

function absentText() {
    var lines = [];
    LAST_LIST.forEach(function (s) {
        lines.push((s.studentNo || '') + ',' + (s.studentName || '') + ',' + (s.className || ''));
    });
    return lines.join('\n');
}

function copyAbsent() {
    var text = absentText();
    if (!text) { alert('当前名单为空'); return; }
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(function () { alert('已复制 ' + LAST_LIST.length + ' 条'); });
        return;
    }
    var ta = document.createElement('textarea');
    ta.value = text;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    alert('已复制 ' + LAST_LIST.length + ' 条');
}

function exportAbsent() {
    var text = absentText();
    if (!text) { alert('当前名单为空'); return; }
    var blob = new Blob(['\ufeff' + text], { type: 'text/csv;charset=utf-8' });
    var url = URL.createObjectURL(blob);
    var a = document.createElement('a');
    a.href = url;
    a.download = '缺考名单_' + ((CURRENT_EXAM && CURRENT_EXAM.name) ? CURRENT_EXAM.name : EXAM_ID) + '.csv';
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(function () { URL.revokeObjectURL(url); }, 2000);
}

function loadNotices() {
    if (!EXAM_ID) return;
    apiGet('/api/notice/list?examId=' + encodeURIComponent(EXAM_ID)).then(function (res) {
        var tbody = document.getElementById('noticeBody');
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="4"><div class="empty-tip">'
                + escText(res && res.msg ? res.msg : '通知加载失败') + '</div></td></tr>';
            return;
        }
        renderNotices(res.data || []);
    }).catch(function () { });
}

function renderNotices(list) {
    var tbody = document.getElementById('noticeBody');
    document.getElementById('noticeForm').style.display = (EXAM_STATUS === 1) ? 'flex' : 'none';
    if (!list.length) {
        tbody.innerHTML = '<tr><td colspan="4"><div class="empty-tip">本场考试暂无通知</div></td></tr>';
        return;
    }
    tbody.innerHTML = '';
    list.forEach(function (n) {
        var tr = document.createElement('tr');
        var tdContent = document.createElement('td');
        tdContent.textContent = n.content || '';
        tr.appendChild(tdContent);
        var tdTime = document.createElement('td');
        tdTime.textContent = fmtTime(n.createTime);
        tr.appendChild(tdTime);
        var tdName = document.createElement('td');
        tdName.textContent = n.teacherName || '—';
        tr.appendChild(tdName);
        var tdOp = document.createElement('td');
        var a = document.createElement('a');
        a.className = 'btn-mini btn-mini-danger';
        a.href = '#';
        a.textContent = '删除';
        a.onclick = function () { return deleteNotice(n.id); };
        tdOp.appendChild(a);
        tr.appendChild(tdOp);
        tbody.appendChild(tr);
    });
}

function publishNotice() {
    var input = document.getElementById('noticeInput');
    var content = (input.value || '').trim();
    if (!content) { alert('通知内容不能为空'); return false; }
    if (content.length > 500) { alert('通知内容不能超过500字'); return false; }
    var body = new URLSearchParams();
    body.append('examId', EXAM_ID);
    body.append('content', content);
    fetch(CTX + '/api/notice/add', { method: 'POST', body: body, credentials: 'same-origin' })
        .then(function (r) { return r.json(); })
        .then(function (res) {
            if (!res || res.code !== 200) { alert((res && res.msg) || '发布失败'); return; }
            input.value = '';
            loadNotices();
        }).catch(function () { alert('发布失败，请稍后重试'); });
    return false;
}

function deleteNotice(id) {
    if (!confirm('确定删除这条通知吗？')) return false;
    var body = new URLSearchParams();
    body.append('id', id);
    fetch(CTX + '/api/notice/delete', { method: 'POST', body: body, credentials: 'same-origin' })
        .then(function (r) { return r.json(); })
        .then(function (res) {
            if (!res || res.code !== 200) { alert((res && res.msg) || '删除失败'); return; }
            loadNotices();
        }).catch(function () { alert('删除失败，请稍后重试'); });
    return false;
}

Array.prototype.forEach.call(document.querySelectorAll('.stat-card'), function (c) {
    c.onclick = function () { setFilter(c.getAttribute('data-filter')); };
});

setFilter('all');
loadExams().then(function () { refreshAll(); });
</script>
