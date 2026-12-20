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
    .op-btns .btn-clean{
        border:1px solid #ef4444;
        color:#ef4444;
        background:#fff;
    }
    .op-btns .btn-clean:hover{
        background:#fef2f2;
    }
    .op-btns .btn-blue:disabled,
    .op-btns .btn-plain:disabled,
    .op-btns .btn-clean:disabled{
        opacity:1;
        cursor:not-allowed;
        filter:none;
        box-shadow:none;
        background:#f5f6fa;
        color:#a8abb2;
        border:1px solid #e9ebf2;
    }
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
    <div class="field-row op-btns" style="gap:12px; flex-wrap:wrap;">
        <button type="button" class="btn-blue" id="btnDownload" onclick="downloadAllPapers()">下载答卷打包</button>
        <button type="button" class="btn-plain" id="btnExport" onclick="exportExamInfo()">导出提交信息</button>
        <button type="button" class="btn-plain btn-clean" id="btnClean" onclick="cleanExam()">清理考试</button>
    </div>
    <div class="panel-note" id="opStatusTip" style="margin-top:10px;">加载中…</div>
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
var CURRENT_EXAM_STATUS = null;
var PAPER_DOWNLOADED = 0;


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
    var keep = EXAM_ID || document.getElementById('examSelect').value || '';
    return apiGet('/api/exam/list').then(function (res) {
        var all = (res && res.data) || [];
        EXAMS = all.filter(function (e) { return e.status === 2 || e.status === 3; });
        var sel = document.getElementById('examSelect');
        sel.innerHTML = '';
        if (!EXAMS.length) {
            sel.innerHTML = '<option value="">暂无已结束的考试</option>';
            EXAM_ID = '';
            CURRENT_EXAM_STATUS = null;
            PAPER_DOWNLOADED = 0;
            document.getElementById('scoreBody').innerHTML =
                '<tr><td colspan="6"><div class="empty-tip">只有已结束（或已清理）的考试才能录入成绩</div></td></tr>';
            document.getElementById('scoreStat').style.display = 'none';
            document.getElementById('saveBtn').disabled = true;
            refreshOpButtons();
            return;
        }
        EXAMS.forEach(function (e) {
            var op = document.createElement('option');
            op.value = e.id;
            op.textContent = e.name + '（#' + e.id + ' · ' + (STATUS_TEXT[e.status] || '未知') + '）';
            sel.appendChild(op);
        });
        var stillThere = false;
        for (var i = 0; i < EXAMS.length; i++) {
            if (String(EXAMS[i].id) === String(keep)) { stillThere = true; break; }
        }
        sel.value = stillThere ? String(keep) : String(EXAMS[0].id);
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
    if (!e) {
        meta.innerText = '';
        CURRENT_EXAM_STATUS = null;
        PAPER_DOWNLOADED = 0;
        refreshOpButtons();
        return;
    }
    var end = e.actualEndTime || e.startTime;
    meta.innerText = '状态：' + (STATUS_TEXT[e.status] || '未知')
        + ' · 创建者：' + (e.creatorName ? e.creatorName : '—')
        + (end ? (' · 时间：' + fmtTime(end)) : '');
    CURRENT_EXAM_STATUS = e.status;
    PAPER_DOWNLOADED = e.paperDownloaded || 0;
    refreshOpButtons();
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
        refreshOpButtons();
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

function setOpTip(text, color) {
    var tip = document.getElementById('opStatusTip');
    if (!tip) return;
    tip.innerText = text;
    tip.style.color = color;
}

function refreshOpButtons() {
    var btnDownload = document.getElementById('btnDownload');
    var btnExport = document.getElementById('btnExport');
    var btnClean = document.getElementById('btnClean');
    var btnSave = document.getElementById('saveBtn');
    if (!btnDownload) return;

    btnDownload.disabled = false;
    btnExport.disabled = false;
    btnClean.disabled = false;
    if (btnSave) btnSave.disabled = false;

    if (!EXAM_ID || CURRENT_EXAM_STATUS === null) {
        btnDownload.disabled = true;
        btnExport.disabled = true;
        btnClean.disabled = true;
        if (btnSave) btnSave.disabled = true;
        setOpTip('暂无可操作的考试', '#6b7280');
        return;
    }

    if (CURRENT_EXAM_STATUS === 3) {
        btnDownload.disabled = true;
        btnExport.disabled = true;
        btnClean.disabled = true;
        if (btnSave) btnSave.disabled = true;
        setOpTip('本场考试已完成清理，所有操作已禁用', '#6b7280');
        return;
    }

    if (CURRENT_EXAM_STATUS !== 2) {
        btnDownload.disabled = true;
        btnExport.disabled = true;
        btnClean.disabled = true;
        if (btnSave) btnSave.disabled = true;
        setOpTip('考试未结束，无法执行考后操作', '#f59e0b');
        return;
    }

    if (PAPER_DOWNLOADED !== 1) {
        btnClean.disabled = true;
        setOpTip('请先完成答卷打包下载后再执行清理操作', '#f59e0b');
    } else {
        btnClean.disabled = false;
        setOpTip('答卷已下载，可执行清理操作', '#16a34a');
    }
}

function readErrorMsg(res) {
    return res.text().then(function (t) {
        var msg = '';
        try {
            var json = JSON.parse(t);
            msg = json.msg || json.message || '';
        } catch (e) { }
        return msg;
    });
}

function triggerDownload(blob, res, fallbackName) {
    var a = document.createElement('a');
    var urlObj = URL.createObjectURL(blob);
    a.href = urlObj;
    var disp = res.headers.get('content-disposition') || '';
    var fileName = fallbackName;
    var star = disp.match(/filename\*=UTF-8''([^;\n]+)/i);
    if (star) {
        fileName = decodeURIComponent(star[1].trim());
    } else {
        var plain = disp.match(/filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/);
        if (plain) fileName = decodeURIComponent(plain[1].replace(/['"]/g, '').trim());
    }
    a.download = fileName;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    setTimeout(function () { URL.revokeObjectURL(urlObj); }, 3000);
}

function downloadAllPapers() {
    if (!EXAM_ID) {
        setOpTip('请先选择一场已结束的考试', '#f59e0b');
        return;
    }
    var btn = document.getElementById('btnDownload');
    btn.disabled = true;
    setOpTip('正在打包答卷，请稍候…', '#7b83a3');
    fetch(CTX + '/api/exam/downloadAll?examId=' + encodeURIComponent(EXAM_ID), { credentials: 'same-origin' })
        .then(function (res) {
            if (res.status === 401) {
                location.href = CTX + '/teacher_login.jsp';
                throw new Error('noauth');
            }
            var ct = res.headers.get('content-type') || '';
            if (!res.ok || ct.indexOf('application/json') >= 0) {
                return readErrorMsg(res).then(function (msg) {
                    alert(msg || ('下载失败（HTTP ' + res.status + '）'));
                    throw new Error('fail');
                });
            }
            return res.blob().then(function (blob) {
                if (!blob || blob.size === 0) {
                    alert('下载失败：服务端返回了空文件');
                    return;
                }
                triggerDownload(blob, res, 'exam_' + EXAM_ID + '_all.zip');
                setOpTip('答卷已下载，正在刷新状态…', '#16a34a');
                return fetchExams().then(function () { refreshAll(); });
            });
        })
        .catch(function () {
            btn.disabled = false;
            refreshOpButtons();
        });
}

function exportExamInfo() {
    if (!EXAM_ID) {
        setOpTip('请先选择一场已结束的考试', '#f59e0b');
        return;
    }
    var btn = document.getElementById('btnExport');
    btn.disabled = true;
    setOpTip('正在生成提交信息表格…', '#7b83a3');
    fetch(CTX + '/api/exam/exportInfo?examId=' + encodeURIComponent(EXAM_ID), { credentials: 'same-origin' })
        .then(function (res) {
            if (res.status === 401) {
                location.href = CTX + '/teacher_login.jsp';
                throw new Error('noauth');
            }
            var ct = res.headers.get('content-type') || '';
            if (!res.ok || ct.indexOf('application/json') >= 0) {
                return readErrorMsg(res).then(function (msg) {
                    alert(msg || ('导出失败（HTTP ' + res.status + '）'));
                    throw new Error('fail');
                });
            }
            return res.blob().then(function (blob) {
                if (!blob || blob.size === 0) {
                    alert('导出失败：服务端返回了空文件');
                    return;
                }
                triggerDownload(blob, res, 'exam_' + EXAM_ID + '_submit_info.xls');
                setOpTip('提交信息已导出', '#16a34a');
                btn.disabled = false;
            });
        })
        .catch(function () {
            refreshOpButtons();
            btn.disabled = false;
        });
}

function cleanExam() {
    if (!EXAM_ID) {
        setOpTip('请先选择一场已结束的考试', '#f59e0b');
        return;
    }
    if (!confirm('清理将删除本场考试的学生名单、IP绑定记录、提交记录及服务器提交文件，操作不可撤销，确认继续？')) {
        return;
    }
    var btn = document.getElementById('btnClean');
    btn.disabled = true;
    setOpTip('正在清理考试，请稍候…', '#7b83a3');
    var body = new URLSearchParams();
    body.append('examId', EXAM_ID);
    fetch(CTX + '/api/exam/clean', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: body.toString()
    }).then(function (res) {
        if (res.status === 401) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        var ct = res.headers.get('content-type') || '';
        if (ct.indexOf('application/json') >= 0) {
            return res.json().then(function (json) {
                if (json && json.code === 200) {
                    alert('考试清理成功');
                    return fetchExams().then(function () { refreshAll(); });
                }
                var msg = (json && json.msg) ? json.msg : '清理失败';
                if (msg.indexOf('不允许教师清理') >= 0) {
                    msg = msg + '，请联系管理员在系统配置中开启教师清理权限';
                }
                alert(msg);
                btn.disabled = false;
                refreshOpButtons();
            });
        }
        return res.text().then(function (t) {
            alert('清理失败：' + (t || ('HTTP ' + res.status)));
            btn.disabled = false;
            refreshOpButtons();
        });
    }).catch(function () {
        btn.disabled = false;
        refreshOpButtons();
    });
}

fetchExams().then(function () { refreshAll(); });
</script>
