<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String examId = request.getParameter("examId");
    if (examId == null) examId = "";
    examId = examId.trim();
    if (!examId.matches("\\d+")) {
        examId = "";
    }
    if (examId.isEmpty()) {
%>
<script>
    alert("未指定考试");
    location.href = "<%= request.getContextPath() %>/teacher_exam_list.jsp";
</script>
<%
        return;
    }
%>

<div class="page-title-bar">
    <div class="page-avatar">👨‍🏫</div>
    <div class="page-title">
        <span id="examTitle">学生名单</span>
        <div class="sub">
            考试编号 #<%= examId %> · 共 <span id="stuCount">0</span> 人
            <span id="statusNote"></span>
        </div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">导入 Excel 名单</div>
    <div class="field-row">
        <input type="file" id="importFile" accept=".xls,.xlsx"
               style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px;">
        <button type="button" class="btn-blue" id="importBtn" onclick="importList()">上传</button>
        <span class="panel-note">支持 .xls 与 .xlsx，首行表头：学号、姓名、班级</span>
    </div>
    <div id="importResult" style="display:none; margin-top:16px; border:1px solid #e5e8f0; border-radius:8px; padding:14px 16px; background:#fafbff;">
        <div id="importSummary" style="font-size:14px; line-height:2;"></div>
        <pre id="importDetail" style="display:none; margin:10px 0 0; padding:10px 12px; background:#fff; border:1px solid #eceff6; border-radius:6px; font-size:12.5px; color:#6b7280; max-height:220px; overflow:auto; white-space:pre-wrap;"></pre>
        <button type="button" class="btn-plain" id="copyBtn" style="display:none; margin-top:10px;" onclick="copyDetail()">复制明细</button>
    </div>
</div>

<div class="panel">
    <div class="panel-title">添加单个学生</div>
    <div class="field-row">
        <label>学号</label>
        <input type="text" id="newNo" placeholder="请输入学号">
        <label>姓名</label>
        <input type="text" id="newName" placeholder="请输入姓名">
        <label>班级</label>
        <input type="text" id="newClass" placeholder="请输入班级">
        <button type="button" class="btn-blue" id="addBtn" onclick="addStudent()">添加</button>
    </div>
    <div class="panel-note" id="addState"></div>
</div>

<div class="panel">
    <div class="panel-title">批量粘贴</div>
    <div class="field-row" style="align-items:flex-start;">
        <textarea id="batchText" rows="5" placeholder="一行一个：学号,姓名,班级"
                  style="flex:1; min-width:320px; border:1px solid #dcdfe6; border-radius:4px; padding:8px 10px; font-size:13.5px; font-family:inherit; line-height:1.8;"></textarea>
        <button type="button" class="btn-blue" id="batchBtn" onclick="batchAdd()">批量添加</button>
    </div>
    <div class="panel-note" id="batchState">支持一行一个：<b>学号,姓名,班级</b>；也支持从 Excel 直接复制（制表符分隔），或每个字段单独占一行粘贴</div>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">学生名单</div>
    <div class="field-row" style="margin-bottom:14px;">
        <input type="text" id="searchInput" placeholder="按学号或姓名搜索" oninput="renderStudents()">
        <button type="button" class="btn-plain" onclick="loadStudents()">刷新</button>
    </div>
    <table class="flat-table" id="studentTable">
        <thead>
            <tr>
                <th style="width:170px;">学号</th>
                <th style="width:140px;">姓名</th>
                <th>班级</th>
                <th style="width:120px;">操作</th>
            </tr>
        </thead>
        <tbody id="studentBody">
            <tr><td colspan="4"><div class="empty-tip">正在加载名单…</div></td></tr>
        </tbody>
    </table>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="teacher_exam_list.jsp">返回考试列表</a>
    <a class="btn-plain ms-2" href="teacher_exam_edit.jsp?id=<%= examId %>">编辑考试信息</a>
</div>

<script>
var CTX = '<%= request.getContextPath() %>';
var EXAM_ID = '<%= examId %>';
var STUDENTS = [];
var EXAM_STATUS = null;
var CAN_EDIT = true;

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

function applyEditState() {
    ['importBtn', 'addBtn', 'batchBtn'].forEach(function (id) {
        var b = document.getElementById(id);
        if (!b) return;
        b.disabled = !CAN_EDIT;
        b.style.background = CAN_EDIT ? '' : '#c7cbd6';
    });
}

function guardEdit() {
    if (CAN_EDIT) return true;
    alert('考试已开始，名单只读，不能增删改');
    return false;
}

function loadExam() {
    apiGet('/api/exam/list').then(function (res) {
        var list = (res && res.data) || [];
        for (var i = 0; i < list.length; i++) {
            if (String(list[i].id) === String(EXAM_ID)) {
                document.getElementById('examTitle').innerText = (list[i].name || '本场考试') + ' · 学生名单';
                EXAM_STATUS = list[i].status;
                break;
            }
        }
        if (EXAM_STATUS !== null && EXAM_STATUS !== 0) {
            CAN_EDIT = false;
            document.getElementById('statusNote').innerText = ' · 考试已开始，名单只读';
        }
        applyEditState();
    }).catch(function () { });
}

function loadStudents() {
    apiGet('/api/exam/student/manage?action=list&examId=' + encodeURIComponent(EXAM_ID)).then(function (res) {
        if (!res || res.code !== 200) {
            document.getElementById('studentBody').innerHTML =
                '<tr><td colspan="4"><div class="empty-tip">' + escText(res && res.msg ? res.msg : '名单加载失败') + '</div></td></tr>';
            return;
        }
        STUDENTS = res.data || [];
        document.getElementById('stuCount').innerText = STUDENTS.length;
        renderStudents();
    }).catch(function () { });
}

function renderStudents() {
    var tbody = document.getElementById('studentBody');
    var kw = document.getElementById('searchInput').value.trim().toLowerCase();
    var rows = STUDENTS.filter(function (s) {
        if (!kw) return true;
        return String(s.studentNo || '').toLowerCase().indexOf(kw) >= 0
            || String(s.name || '').toLowerCase().indexOf(kw) >= 0;
    });
    tbody.innerHTML = '';
    if (!rows.length) {
        var tr = document.createElement('tr');
        var td = document.createElement('td');
        td.colSpan = 4;
        td.innerHTML = '<div class="empty-tip">' + (STUDENTS.length ? '没有匹配的学生' : '名单为空，请通过上方导入或添加') + '</div>';
        tr.appendChild(td);
        tbody.appendChild(tr);
        return;
    }
    rows.forEach(function (s) {
        var tr = document.createElement('tr');
        var tdNo = document.createElement('td');
        tdNo.textContent = s.studentNo || '—';
        var tdName = document.createElement('td');
        tdName.textContent = s.name || '—';
        var tdClass = document.createElement('td');
        tdClass.textContent = s.className || '—';
        var tdOp = document.createElement('td');
        var a = document.createElement('a');
        a.className = 'btn-mini btn-mini-danger';
        a.href = '#';
        if (CAN_EDIT) {
            a.textContent = '删除';
            a.onclick = function () { return removeStudent(s.id, s.studentNo, s.name); };
        } else {
            a.textContent = '已锁定';
            a.style.color = '#c0c4cc';
            a.style.borderColor = '#e5e8f0';
            a.style.pointerEvents = 'none';
            a.title = '考试已开始，名单只读';
        }
        tdOp.appendChild(a);
        tr.appendChild(tdNo);
        tr.appendChild(tdName);
        tr.appendChild(tdClass);
        tr.appendChild(tdOp);
        tbody.appendChild(tr);
    });
}

function addStudent() {
    if (!guardEdit()) return;
    var no = document.getElementById('newNo').value.trim();
    var name = document.getElementById('newName').value.trim();
    var cls = document.getElementById('newClass').value.trim();
    var state = document.getElementById('addState');
    if (!no || !name) {
        state.innerText = '学号和姓名不能为空';
        state.style.color = '#ef4444';
        return;
    }
    for (var i = 0; i < STUDENTS.length; i++) {
        if (String(STUDENTS[i].studentNo) === no) {
            state.innerText = '学号 ' + no + ' 已在本场考试名单中';
            state.style.color = '#ef4444';
            return;
        }
    }
    var body = new URLSearchParams();
    body.append('action', 'add');
    body.append('examId', EXAM_ID);
    body.append('studentNo', no);
    body.append('name', name);
    body.append('className', cls);
    document.getElementById('addBtn').disabled = true;
    apiPost('/api/exam/student/manage', body.toString()).then(function (res) {
        applyEditState();
        if (res && res.code === 200) {
            state.innerText = '添加成功：' + no + ' ' + name;
            state.style.color = '#16a34a';
            document.getElementById('newNo').value = '';
            document.getElementById('newName').value = '';
            document.getElementById('newClass').value = '';
            loadStudents();
            return;
        }
        state.innerText = res && res.msg ? res.msg : '添加失败';
        state.style.color = '#ef4444';
    }).catch(function () {
        applyEditState();
        state.innerText = '网络异常，添加失败';
        state.style.color = '#ef4444';
    });
}

function parseBatch(text) {
    var lines = text.split(/\r?\n/).map(function (x) { return x.trim(); }).filter(function (x) { return x; });
    var rows = [];
    lines.forEach(function (line) {
        var fields = line.split(/[,，\t]/).map(function (x) { return x.trim(); }).filter(function (x) { return x; });
        if (fields.length === 1 && /\s/.test(fields[0])) {
            var bySpace = fields[0].split(/\s+/);
            if (bySpace.length > 1 && bySpace.length <= 3) fields = bySpace;
        }
        rows.push({ line: line, fields: fields });
    });
    var items = [];
    var errors = [];
    var allHaveTwo = rows.every(function (r) { return r.fields.length >= 2; });
    if (allHaveTwo) {
        rows.forEach(function (r) {
            items.push({ no: r.fields[0], name: r.fields[1], cls: r.fields[2] || '' });
        });
        return { items: items, errors: errors };
    }
    var flat = [];
    rows.forEach(function (r) { r.fields.forEach(function (f) { flat.push(f); }); });
    if (flat.length % 3 === 0) {
        for (var i = 0; i < flat.length; i += 3) {
            items.push({ no: flat[i], name: flat[i + 1], cls: flat[i + 2] || '' });
        }
        return { items: items, errors: errors };
    }
    rows.forEach(function (r, i) {
        if (r.fields.length >= 2) {
            items.push({ no: r.fields[0], name: r.fields[1], cls: r.fields[2] || '' });
        } else {
            errors.push('第' + (i + 1) + '行「' + r.line + '」缺少姓名');
        }
    });
    return { items: items, errors: errors };
}

function batchAdd() {
    if (!guardEdit()) return;
    var text = document.getElementById('batchText').value.trim();
    var state = document.getElementById('batchState');
    if (!text) {
        state.innerText = '请先粘贴名单';
        state.style.color = '#ef4444';
        return;
    }
    var parsed = parseBatch(text);
    var items = parsed.items;
    var errors = parsed.errors;
    if (!items.length) {
        state.innerText = errors.join('；') || '没有识别到可添加的数据，请按「学号,姓名,班级」一行一个填写';
        state.style.color = '#ef4444';
        return;
    }

    var existMap = {};
    STUDENTS.forEach(function (s) { existMap[String(s.studentNo)] = true; });
    var todo = [];
    var existList = [];
    items.forEach(function (it) {
        var k = String(it.no);
        if (existMap[k]) {
            existList.push(it.no);
            return;
        }
        existMap[k] = true;
        todo.push(it);
    });

    if (!todo.length) {
        var skipped = '成功 0 条，已存在 ' + existList.length + ' 条，失败 0 条';
        if (errors.length) skipped += '，格式错误 ' + errors.length + ' 行';
        state.innerText = skipped + (existList.length ? '：' + existList.join('、') : '');
        state.style.color = '#f59e0b';
        document.getElementById('batchText').value = '';
        return;
    }

    document.getElementById('batchBtn').disabled = true;
    state.style.color = '#7b83a3';
    state.innerText = '已识别 ' + items.length + ' 条（其中已存在 ' + existList.length + ' 条），正在提交 0/' + todo.length;

    var okCount = 0;
    var failList = [];
    var idx = 0;

    function next() {
        if (idx >= todo.length) {
            applyEditState();
            var msg = '成功 ' + okCount + ' 条，已存在 ' + existList.length + ' 条，失败 ' + failList.length + ' 条';
            if (errors.length) msg += '，格式错误 ' + errors.length + ' 行';
            state.innerText = msg;
            state.style.color = (failList.length || existList.length) ? '#f59e0b' : '#16a34a';
            if (failList.length) state.innerText += '：' + failList.join('；');
            document.getElementById('batchText').value = '';
            loadStudents();
            return;
        }
        var it = todo[idx];
        var body = new URLSearchParams();
        body.append('action', 'add');
        body.append('examId', EXAM_ID);
        body.append('studentNo', it.no);
        body.append('name', it.name);
        body.append('className', it.cls);
        apiPost('/api/exam/student/manage', body.toString()).then(function (res) {
            if (res && res.code === 200) okCount++;
            else failList.push(it.no + ' ' + (res && res.msg ? res.msg : '添加失败'));
        }).catch(function () {
            failList.push(it.no + ' 网络异常');
        }).then(function () {
            idx++;
            state.innerText = '正在提交 ' + idx + '/' + todo.length;
            next();
        });
    }
    next();
}

function removeStudent(id, no, name) {
    if (!guardEdit()) return false;
    if (!confirm('确定将「' + no + ' ' + name + '」从本场考试名单中删除吗？')) {
        return false;
    }
    apiGet('/api/exam/student/manage?action=delete&id=' + encodeURIComponent(id)).then(function (res) {
        if (res && res.code === 200) {
            loadStudents();
            return;
        }
        alert(res && res.msg ? res.msg : '删除失败');
    }).catch(function () { });
    return false;
}

function importList() {
    if (!guardEdit()) return;
    var input = document.getElementById('importFile');
    if (!input.files || input.files.length === 0) {
        alert('请先选择学生名单文件');
        return;
    }
    var f = input.files[0];
    var lowerName = f.name.toLowerCase();
    if (!lowerName.endsWith('.xls') && !lowerName.endsWith('.xlsx')) {
        alert('只支持 .xls 或 .xlsx 名单文件');
        return;
    }
    var fd = new FormData();
    fd.append('examId', EXAM_ID);
    fd.append('file', f);

    var btn = document.getElementById('importBtn');
    btn.disabled = true;
    btn.innerText = '上传中…';

    apiPost('/api/exam/student/import', fd).then(function (res) {
        applyEditState();
        btn.innerText = '上传';
        if (!res || res.code !== 200) {
            alert(res && res.msg ? res.msg : '导入失败');
            return;
        }
        var d = res.data || {};
        var box = document.getElementById('importResult');
        box.style.display = 'block';
        document.getElementById('importSummary').innerHTML =
            '导入完成：成功 <b style="color:#16a34a;">' + (d.success || 0) + '</b> 条，'
            + '重复跳过 <b style="color:#f59e0b;">' + (d.duplicate || 0) + '</b> 条，'
            + '失败 <b style="color:#ef4444;">' + (d.invalid || 0) + '</b> 条';

        var lines = [];
        (d.invalidDetails || []).forEach(function (x) { lines.push('[失败] ' + x); });
        (d.duplicateDetails || []).forEach(function (x) { lines.push('[重复] ' + x); });
        var pre = document.getElementById('importDetail');
        var copyBtn = document.getElementById('copyBtn');
        if (lines.length) {
            pre.textContent = lines.join('\n');
            pre.style.display = 'block';
            copyBtn.style.display = 'inline-block';
        } else {
            pre.style.display = 'none';
            copyBtn.style.display = 'none';
        }
        input.value = '';
        loadStudents();
    }).catch(function () {
        applyEditState();
        btn.innerText = '上传';
        alert('网络异常，导入失败');
    });
}

function copyDetail() {
    var text = document.getElementById('importDetail').textContent;
    if (!text) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(function () { alert('已复制'); });
        return;
    }
    var ta = document.createElement('textarea');
    ta.value = text;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    alert('已复制');
}

function escText(s) {
    var d = document.createElement('div');
    d.textContent = s == null ? '' : String(s);
    return d.innerHTML;
}

loadExam();
loadStudents();
</script>
