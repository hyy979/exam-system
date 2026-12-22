<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.henu.exam.entity.User" %>
<%
    User loginUser = (User) session.getAttribute("loginUser");
    Integer role = (loginUser == null) ? null : loginUser.getRole();
    Integer isAdmin = (loginUser == null) ? null : loginUser.getIsAdmin();
    boolean isAdminUser = (role != null && role == 1) || (isAdmin != null && isAdmin == 1);
    if (!isAdminUser) {
        response.sendRedirect(request.getContextPath() + "/admin_login.jsp");
        return;
    }
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>系统配置</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <style>
        body{ padding-top:70px; min-height:100vh; display:flex; flex-direction:column; background:#f0f2ff; }
        .container-main{ flex:1; }
        .cfg-input{ width:170px; padding:6px 9px; border:1px solid #dcdfe6; border-radius:6px; font-size:13.5px; }
        .cfg-input.invalid{ border-color:#ef4444; background:#fef2f2; }
        .cfg-err{ font-size:12.5px; color:#ef4444; margin-top:4px; min-height:16px; }
        .cfg-key{ font-family:Consolas, Monaco, monospace; font-size:13px; color:#4b5563; }
    </style>
</head>
<body>
<%@ include file="header.jsp" %>

<div class="container container-main">
    <div class="d-flex flex-wrap align-items-center justify-content-between mt-4 mb-3 gap-2">
        <div>
            <h4 class="mb-1">系统配置</h4>
            <div class="text-muted" style="font-size:13.5px;">仅管理员可修改，保存后立即生效</div>
        </div>
        <a href="<%= ctx %>/admin_main.jsp" class="btn btn-outline-primary btn-sm">返回管理员主页</a>
    </div>

    <div class="card mb-4">
        <div class="card-body">
            <table class="table align-middle mb-0">
                <thead>
                <tr>
                    <th style="width:240px;">配置项</th>
                    <th>说明</th>
                    <th style="width:240px;">当前值</th>
                </tr>
                </thead>
                <tbody id="cfgBody">
                <tr><td colspan="3" class="text-muted">正在加载…</td></tr>
                </tbody>
            </table>
            <div class="d-flex flex-wrap align-items-center gap-3 mt-3">
                <button type="button" class="btn btn-primary" id="saveBtn" onclick="saveConfig()">保存配置</button>
                <span class="text-muted" id="saveState" style="font-size:13px;">数值项不能为负；开关项只能为 0 或 1</span>
            </div>

            <hr class="my-3">

            <!-- 配置 XML 备份与恢复（角色 9：XML 文件访问） -->
            <div class="d-flex flex-wrap align-items-center gap-3">
                <button type="button" class="btn btn-outline-secondary" onclick="exportXml()">导出配置 XML</button>
                <label class="btn btn-outline-secondary mb-0" style="cursor:pointer;">
                    导入配置 XML
                    <input type="file" id="importXmlFile" accept=".xml" hidden onchange="importXml(this)">
                </label>
                <span class="text-muted" id="xmlState" style="font-size:13px;">配置可导出为 XML 备份，换机器部署时一键恢复</span>
            </div>
        </div>
    </div>
</div>

<%@ include file="footer.jsp" %>

<script>
var CTX = '<%= ctx %>';
var ITEMS = [];
var BOOLEAN_KEYS = ['allow_teacher_clean'];
var INT_KEYS = ['manual_open_threshold', 'page_size', 'timer_interval', 'upload_max_size', 'upload_min_size', 'notice_keep_minutes'];
var UNIT_HINT = {
    allow_teacher_clean: '（0 否 / 1 是）',
    manual_open_threshold: '（分钟）',
    page_size: '（条）',
    timer_interval: '（秒）',
    upload_max_size: '（字节）',
    upload_min_size: '（字节）',
    notice_keep_minutes: '（分钟）'
};

function escText(s) {
    var d = document.createElement('div');
    d.textContent = s == null ? '' : String(s);
    return d.innerHTML;
}

function setState(text, color) {
    var el = document.getElementById('saveState');
    el.innerText = text;
    el.style.color = color || '#7b83a3';
}

function apiGet(url) {
    return fetch(CTX + url, { credentials: 'same-origin' }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/admin_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && res.code === 403) {
            location.href = CTX + '/admin_login.jsp';
            throw new Error('noauth');
        }
        return res;
    });
}

function loadConfig() {
    var tbody = document.getElementById('cfgBody');
    tbody.innerHTML = '<tr><td colspan="3" class="text-muted">正在加载…</td></tr>';
    document.getElementById('saveBtn').disabled = true;
    apiGet('/api/config/list').then(function (res) {
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="3" class="text-muted">' +
                escText(res && res.msg ? res.msg : '配置加载失败') + '</td></tr>';
            return;
        }
        ITEMS = res.data || [];
        renderRows();
        document.getElementById('saveBtn').disabled = false;
    }).catch(function () { });
}

function renderRows() {
    var tbody = document.getElementById('cfgBody');
    tbody.innerHTML = '';
    if (!ITEMS.length) {
        var emptyTr = document.createElement('tr');
        var emptyTd = document.createElement('td');
        emptyTd.colSpan = 3;
        emptyTd.className = 'text-muted';
        emptyTd.innerText = '暂无可配置项';
        emptyTr.appendChild(emptyTd);
        tbody.appendChild(emptyTr);
        return;
    }
    ITEMS.forEach(function (it) {
        var tr = document.createElement('tr');

        var tdKey = document.createElement('td');
        var keySpan = document.createElement('span');
        keySpan.className = 'cfg-key';
        keySpan.textContent = it.configKey == null ? '' : String(it.configKey);
        tdKey.appendChild(keySpan);
        tr.appendChild(tdKey);

        var tdDesc = document.createElement('td');
        tdDesc.style.fontSize = '13.5px';
        tdDesc.textContent = (it.description || '') + unitOf(it.configKey, it.description);
        tr.appendChild(tdDesc);

        var tdVal = document.createElement('td');
        var input = document.createElement('input');
        input.type = 'text';
        input.className = 'cfg-input';
        input.value = it.configValue == null ? '' : String(it.configValue);
        input.setAttribute('data-key', it.configKey);
        input.setAttribute('data-original', it.configValue == null ? '' : String(it.configValue));
        input.oninput = function () {
            input.className = 'cfg-input';
            var box = input.parentNode.querySelector('.cfg-err');
            if (box) box.innerText = '';
        };
        tdVal.appendChild(input);

        var errBox = document.createElement('div');
        errBox.className = 'cfg-err';
        tdVal.appendChild(errBox);
        tr.appendChild(tdVal);

        tbody.appendChild(tr);
    });
}

function unitOf(key, desc) {
    var hint = UNIT_HINT[key] || '';
    if (!hint) return '';
    var bare = hint.replace(/[（）]/g, '');
    if (desc && desc.indexOf(bare) >= 0) return '';
    return hint;
}

function validateValue(key, v) {
    if (BOOLEAN_KEYS.indexOf(key) >= 0) {
        return (v === '0' || v === '1') ? '' : '只能填 0 或 1';
    }
    if (INT_KEYS.indexOf(key) >= 0) {
        if (!/^\d+$/.test(v)) return '必须是非负整数';
        if (key === 'timer_interval' && Number(v) < 10) return '不能小于 10 秒';
        return '';
    }
    return '';
}

function saveConfig() {
    var inputs = document.querySelectorAll('#cfgBody .cfg-input');
    var payload = {};
    var changed = 0;
    var badCount = 0;

    Array.prototype.forEach.call(inputs, function (input) {
        input.className = 'cfg-input';
        var box = input.parentNode.querySelector('.cfg-err');
        if (box) box.innerText = '';
    });

    Array.prototype.forEach.call(inputs, function (input) {
        var key = input.getAttribute('data-key');
        var v = input.value.trim();
        var errMsg = validateValue(key, v);
        if (errMsg) {
            input.className = 'cfg-input invalid';
            var box = input.parentNode.querySelector('.cfg-err');
            if (box) box.innerText = errMsg;
            badCount++;
            return;
        }
        if (v !== input.getAttribute('data-original')) {
            changed++;
            payload[key] = v;
        }
    });

    if (badCount) {
        setState('有 ' + badCount + ' 项不合法，请按输入框下方提示修正', '#ef4444');
        return;
    }
    if (!changed) {
        setState('没有改动，无需保存', '#f59e0b');
        return;
    }

    var btn = document.getElementById('saveBtn');
    btn.disabled = true;
    setState('正在保存 ' + changed + ' 项…');

    fetch(CTX + '/api/config/save', {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/json;charset=UTF-8' },
        body: JSON.stringify(payload)
    }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/admin_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        btn.disabled = false;
        if (res && res.code === 403) {
            location.href = CTX + '/admin_login.jsp';
            return;
        }
        if (!res || res.code !== 200) {
            setState(res && res.msg ? res.msg : '保存失败', '#ef4444');
            return;
        }
        var d = res.data || {};
        setState('配置保存成功，已更新 ' + (d.updated == null ? changed : d.updated) + ' 项', '#16a34a');
        loadConfig();
    }).catch(function () {
        btn.disabled = false;
        setState('网络异常，请重试', '#ef4444');
    });
}

function setXmlState(text, color) {
    var el = document.getElementById('xmlState');
    if (!el) return;
    el.innerText = text;
    el.style.color = color || '#7b83a3';
}

// 导出：GET /api/config/exportXml，按后端返回的文件名下载
function exportXml() {
    setXmlState('正在导出…');
    fetch(CTX + '/api/config/exportXml', { credentials: 'same-origin' }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/admin_login.jsp';
            throw new Error('noauth');
        }
        if (!r.ok) throw new Error('http ' + r.status);
        var cd = r.headers.get('Content-Disposition') || '';
        var m = /filename="?([^";]+)"?/.exec(cd);
        var name = m ? m[1] : 'exam-config.xml';
        return r.blob().then(function (b) { return { blob: b, name: name }; });
    }).then(function (o) {
        var url = URL.createObjectURL(o.blob);
        var a = document.createElement('a');
        a.href = url;
        a.download = o.name;
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 2000);
        setXmlState('导出成功：' + o.name, '#16a34a');
    }).catch(function (e) {
        if (e && e.message === 'noauth') return;
        setXmlState('导出失败，请重试', '#ef4444');
    });
}

// 导入：POST /api/config/importXml（multipart）
function importXml(input) {
    var f = input.files && input.files[0];
    if (!f) return;
    if (!/\.xml$/i.test(f.name)) {
        setXmlState('请选择 .xml 配置文件', '#ef4444');
        input.value = '';
        return;
    }
    var fd = new FormData();
    fd.append('file', f);
    setXmlState('正在导入 ' + f.name + ' …');

    fetch(CTX + '/api/config/importXml', {
        method: 'POST',
        credentials: 'same-origin',
        body: fd
    }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/admin_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (res && res.code === 403) {
            location.href = CTX + '/admin_login.jsp';
            return;
        }
        if (!res || res.code !== 200) {
            setXmlState(res && res.msg ? res.msg : '导入失败', '#ef4444');
            return;
        }
        var d = res.data || {};
        setXmlState('导入成功，已更新 ' + (d.updated == null ? 0 : d.updated) + ' 项', '#16a34a');
        loadConfig();
    }).catch(function (e) {
        if (e && e.message === 'noauth') return;
        setXmlState('网络异常，导入失败', '#ef4444');
    }).then(function () {
        input.value = '';
    });
}

loadConfig();
</script>
</body>
</html>
