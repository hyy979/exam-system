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
    <title>教师账号管理</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
    <style>
        body{ padding-top:70px; min-height:100vh; display:flex; flex-direction:column; background:#f0f2ff; }
        .container-main{ flex:1; }
        .toolbar-input{ width:240px; height:34px; padding:5px 12px; border:1px solid #dcdfe6; border-radius:8px; font-size:13.5px; }
        .toolbar-input:focus{ border-color:#6366f1; box-shadow:0 0 0 3px rgba(99,102,241,.12); outline:none; }
        .tool-btn{ min-width:76px; }
        .tbl-user{ font-size:13.5px; }
        .tag-role{ display:inline-block; padding:2px 9px; border-radius:10px; font-size:12.5px; line-height:20px; }
        .tag-sys{ background:#eef2ff; color:#4f46e5; }
        .tag-admin{ background:#ecfdf5; color:#059669; }
        .tag-teacher{ background:#f4f4f5; color:#52525b; }
        .op-link{ font-size:13px; padding:0 8px; }
        .op-link.danger{ color:#ef4444; }
        .page-note{ font-size:13px; color:#7b83a3; }
        .tab-card{ background:#ffffff; border:1px solid #e6e8f0; border-top:none; border-radius:0 0 12px 12px; }
        .tab-card .card-body{ padding:20px 22px; }
    </style>
</head>
<body>
<%@ include file="header.jsp" %>

<div class="container container-main">
    <div class="d-flex flex-wrap align-items-center justify-content-between mt-4 mb-3 gap-2">
        <div>
            <h4 class="mb-1">教师账号管理</h4>
            <div class="text-muted" style="font-size:13.5px;">新增、修改、删除教师账号，并可从教师中指定管理员</div>
        </div>
        <a href="<%= ctx %>/admin_main.jsp" class="btn btn-outline-primary btn-sm">返回管理员主页</a>
    </div>

    <ul class="nav nav-tabs mt-2" role="tablist">
        <li class="nav-item" role="presentation">
            <button class="nav-link active" data-bs-toggle="tab" data-bs-target="#tabTeacher" type="button" role="tab">教师账号</button>
        </li>
        <li class="nav-item" role="presentation">
            <button class="nav-link" data-bs-toggle="tab" data-bs-target="#tabAdmin" type="button" role="tab">管理员账号</button>
        </li>
    </ul>

    <div class="tab-content">
        <div class="tab-pane fade show active" id="tabTeacher" role="tabpanel">
            <div class="tab-card">
                <div class="card-body">
                    <div class="d-flex flex-wrap align-items-center gap-2 mb-3">
                        <input type="text" id="keyword" class="toolbar-input" placeholder="按工号或姓名搜索">
                        <button type="button" class="btn btn-primary btn-sm tool-btn" onclick="doSearch()">查询</button>
                        <button type="button" class="btn btn-outline-primary btn-sm tool-btn" onclick="doReset()">重置</button>
                        <div class="ms-auto">
                            <button type="button" class="btn btn-primary btn-sm" onclick="openAdd()">新增教师</button>
                        </div>
                    </div>

                    <div class="table-responsive">
                        <table class="table align-middle mb-0 tbl-user">
                            <thead>
                            <tr>
                                <th style="width:80px;">ID</th>
                                <th style="width:170px;">工号</th>
                                <th>姓名</th>
                                <th style="width:140px;">身份</th>
                                <th style="width:230px;">操作</th>
                            </tr>
                            </thead>
                            <tbody id="teacherBody">
                            <tr><td colspan="5" class="text-muted">正在加载…</td></tr>
                            </tbody>
                        </table>
                    </div>

                    <div class="d-flex flex-wrap align-items-center gap-2 mt-3">
                        <button type="button" class="btn btn-outline-primary btn-sm tool-btn" id="prevBtn" onclick="prevPage()">上一页</button>
                        <button type="button" class="btn btn-outline-primary btn-sm tool-btn" id="nextBtn" onclick="nextPage()">下一页</button>
                        <span class="page-note" id="pageInfo"></span>
                        <span class="page-note ms-auto" id="opState"></span>
                    </div>
                </div>
            </div>
        </div>

        <div class="tab-pane fade" id="tabAdmin" role="tabpanel">
            <div class="tab-card">
                <div class="card-body">
                    <div class="d-flex flex-wrap align-items-center justify-content-between mb-3 gap-2">
                        <span class="page-note">管理员身份可指定、可取消；系统内置管理员账号用于保证系统始终有管理员可登录，不可取消</span>
                        <button type="button" class="btn btn-primary btn-sm" onclick="openAddAdmin()">新增管理员</button>
                    </div>
                    <div class="table-responsive">
                        <table class="table align-middle mb-0 tbl-user">
                            <thead>
                            <tr>
                                <th style="width:80px;">ID</th>
                                <th style="width:170px;">工号</th>
                                <th>姓名</th>
                                <th style="width:140px;">类型</th>
                                <th style="width:170px;">操作</th>
                            </tr>
                            </thead>
                            <tbody id="adminBody">
                            <tr><td colspan="5" class="text-muted">正在加载…</td></tr>
                            </tbody>
                        </table>
                    </div>
                    <div class="d-flex flex-wrap align-items-center gap-2 mt-3">
                        <button type="button" class="btn btn-outline-primary btn-sm tool-btn" id="aPrevBtn" onclick="aPrevPage()">上一页</button>
                        <button type="button" class="btn btn-outline-primary btn-sm tool-btn" id="aNextBtn" onclick="aNextPage()">下一页</button>
                        <span class="page-note" id="aPageInfo"></span>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<div class="modal fade" id="teacherModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog">
        <div class="modal-content">
            <div class="modal-header">
                <h6 class="modal-title" id="modalTitle">新增教师</h6>
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="关闭"></button>
            </div>
            <div class="modal-body">
                <input type="hidden" id="modalMode">
                <input type="hidden" id="editId">
                <div class="mb-3">
                    <label class="form-label">工号</label>
                    <input type="text" class="form-control form-control-sm" id="formUsername" maxlength="32">
                </div>
                <div class="mb-3">
                    <label class="form-label">姓名</label>
                    <input type="text" class="form-control form-control-sm" id="formName" maxlength="32">
                </div>
                <div class="mb-1" id="pwdWrap">
                    <label class="form-label">初始密码</label>
                    <input type="text" class="form-control form-control-sm" id="formPassword" placeholder="留空默认 123456" maxlength="32">
                </div>
                <div class="text-danger" id="formErr" style="font-size:13px; min-height:18px;"></div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-outline-primary" data-bs-dismiss="modal">取消</button>
                <button type="button" class="btn btn-primary" id="modalSaveBtn" onclick="submitForm()">保存</button>
            </div>
        </div>
    </div>
</div>

<%@ include file="footer.jsp" %>

<div id="toastBox" style="display:none; position:fixed; top:84px; right:24px; z-index:10000; padding:10px 18px; border-radius:8px; font-size:14px; box-shadow:0 8px 24px rgba(31,41,55,.14);"></div>

<script>
var CTX = '<%= ctx %>';
var KEYWORD = '';
var PAGE = 1;
var PAGE_SIZE = 10;
var TOTAL = 0;
var ROWS = [];
var A_PAGE = 1;
var A_PAGE_SIZE = 10;
var A_TOTAL = 0;
var A_ROWS = [];
var modalObj = null;

function escText(s) {
    var d = document.createElement('div');
    d.textContent = s == null ? '' : String(s);
    return d.innerHTML;
}

function setOpState(text, color) {
    var el = document.getElementById('opState');
    el.innerText = text || '';
    el.style.color = color || '#7b83a3';
}

function toastMsg(text, ok) {
    var el = document.getElementById('toastBox');
    el.innerText = text || '';
    el.style.background = ok ? '#ecfdf5' : '#fef2f2';
    el.style.color = ok ? '#059669' : '#dc2626';
    el.style.border = '1px solid ' + (ok ? '#a7f3d0' : '#fecaca');
    el.style.display = 'block';
    if (el._timer) clearTimeout(el._timer);
    el._timer = setTimeout(function () { el.style.display = 'none'; }, 2600);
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

function apiPost(url, params) {
    var body = new URLSearchParams();
    Object.keys(params).forEach(function (k) {
        body.append(k, params[k] == null ? '' : params[k]);
    });
    return fetch(CTX + url, {
        method: 'POST',
        credentials: 'same-origin',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: body.toString()
    }).then(function (r) {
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

function loadTeachers() {
    var tbody = document.getElementById('teacherBody');
    tbody.innerHTML = '<tr><td colspan="5" class="text-muted">正在加载…</td></tr>';
    var url = '/api/admin/teacherList?page=' + PAGE + '&pageSize=' + PAGE_SIZE;
    if (KEYWORD) url += '&keyword=' + encodeURIComponent(KEYWORD);
    apiGet(url).then(function (res) {
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-muted">' +
                escText(res && res.msg ? res.msg : '教师列表加载失败') + '</td></tr>';
            return;
        }
        var d = res.data || {};
        ROWS = d.list || [];
        TOTAL = d.total == null ? ROWS.length : d.total;
        renderTeachers();
    }).catch(function () { });
}

function renderTeachers() {
    var tbody = document.getElementById('teacherBody');
    tbody.innerHTML = '';
    if (!ROWS.length) {
        var emptyTr = document.createElement('tr');
        var emptyTd = document.createElement('td');
        emptyTd.colSpan = 5;
        emptyTd.className = 'text-muted';
        emptyTd.innerText = KEYWORD ? '没有匹配的教师账号' : '暂无教师账号';
        emptyTr.appendChild(emptyTd);
        tbody.appendChild(emptyTr);
        updatePager();
        return;
    }
    ROWS.forEach(function (u) {
        var tr = document.createElement('tr');
        appendTextCell(tr, u.id);
        appendTextCell(tr, u.username);
        appendTextCell(tr, u.name);

        var tdRole = document.createElement('td');
        tdRole.innerHTML = roleTag(u);
        tr.appendChild(tdRole);

        var tdOp = document.createElement('td');

        var editBtn = document.createElement('a');
        editBtn.href = 'javascript:void(0)';
        editBtn.className = 'op-link';
        editBtn.innerText = '编辑';
        editBtn.onclick = function () { openEdit(u); };
        tdOp.appendChild(editBtn);

        if (u.role === 1) {
            var sysSpan = document.createElement('span');
            sysSpan.className = 'op-link text-muted';
            sysSpan.innerText = '系统管理员';
            tdOp.appendChild(sysSpan);
        } else if (u.isAdmin === 1) {
            var cancelBtn = document.createElement('a');
            cancelBtn.href = 'javascript:void(0)';
            cancelBtn.className = 'op-link';
            cancelBtn.innerText = '取消管理员';
            cancelBtn.onclick = function () { cancelAdmin(u); };
            tdOp.appendChild(cancelBtn);
        } else {
            var setBtn = document.createElement('a');
            setBtn.href = 'javascript:void(0)';
            setBtn.className = 'op-link';
            setBtn.innerText = '设为管理员';
            setBtn.onclick = function () { setAdmin(u); };
            tdOp.appendChild(setBtn);
        }

        var delBtn = document.createElement('a');
        delBtn.href = 'javascript:void(0)';
        delBtn.className = 'op-link danger';
        delBtn.innerText = '删除';
        delBtn.onclick = function () { removeTeacher(u, false); };
        tdOp.appendChild(delBtn);

        tr.appendChild(tdOp);
        tbody.appendChild(tr);
    });
    updatePager();
}

function appendTextCell(tr, text) {
    var td = document.createElement('td');
    td.textContent = text == null ? '' : String(text);
    tr.appendChild(td);
}

function roleTag(u) {
    if (u.role === 1) return '<span class="tag-role tag-sys">系统管理员</span>';
    if (u.isAdmin === 1) return '<span class="tag-role tag-admin">管理员</span>';
    return '<span class="tag-role tag-teacher">教师</span>';
}

function updatePager() {
    var pages = Math.max(1, Math.ceil(TOTAL / PAGE_SIZE));
    if (PAGE > pages) PAGE = pages;
    document.getElementById('pageInfo').innerText = '第 ' + PAGE + ' / ' + pages + ' 页，共 ' + TOTAL + ' 条';
    document.getElementById('prevBtn').disabled = PAGE <= 1;
    document.getElementById('nextBtn').disabled = PAGE >= pages;
}

function doSearch() {
    KEYWORD = document.getElementById('keyword').value.trim();
    PAGE = 1;
    loadTeachers();
}

function doReset() {
    document.getElementById('keyword').value = '';
    KEYWORD = '';
    PAGE = 1;
    loadTeachers();
}

function prevPage() {
    if (PAGE <= 1) return;
    PAGE--;
    loadTeachers();
}

function nextPage() {
    var pages = Math.max(1, Math.ceil(TOTAL / PAGE_SIZE));
    if (PAGE >= pages) return;
    PAGE++;
    loadTeachers();
}

function loadAdmins() {
    var tbody = document.getElementById('adminBody');
    tbody.innerHTML = '<tr><td colspan="5" class="text-muted">正在加载…</td></tr>';
    apiGet('/api/admin/adminList?page=' + A_PAGE + '&pageSize=' + A_PAGE_SIZE).then(function (res) {
        if (!res || res.code !== 200) {
            tbody.innerHTML = '<tr><td colspan="5" class="text-muted">' +
                escText(res && res.msg ? res.msg : '管理员列表加载失败') + '</td></tr>';
            return;
        }
        var d = res.data || {};
        A_ROWS = d.list || [];
        A_TOTAL = d.total == null ? A_ROWS.length : d.total;
        renderAdmins();
    }).catch(function () { });
}

function renderAdmins() {
    var tbody = document.getElementById('adminBody');
    tbody.innerHTML = '';
    if (!A_ROWS.length) {
        var emptyTr = document.createElement('tr');
        var emptyTd = document.createElement('td');
        emptyTd.colSpan = 5;
        emptyTd.className = 'text-muted';
        emptyTd.innerText = '暂无管理员账号';
        emptyTr.appendChild(emptyTd);
        tbody.appendChild(emptyTr);
        updateAdminPager();
        return;
    }
    A_ROWS.forEach(function (u) {
        var tr = document.createElement('tr');
        appendTextCell(tr, u.id);
        appendTextCell(tr, u.username);
        appendTextCell(tr, u.name);

        var isBuiltin = (u.role === 1 && String(u.username).toLowerCase() === 'admin');
        var tdType = document.createElement('td');
        tdType.innerHTML = isBuiltin
            ? '<span class="tag-role tag-sys">系统管理员</span>'
            : '<span class="tag-role tag-admin">管理员</span>';
        tr.appendChild(tdType);

        var tdOp = document.createElement('td');
        if (isBuiltin) {
            var lockSpan = document.createElement('span');
            lockSpan.className = 'op-link text-muted';
            lockSpan.innerText = '不可取消';
            lockSpan.title = '系统内置管理员账号，取消后系统将没有管理员可登录；如需调整请先把某位教师设为管理员';
            tdOp.appendChild(lockSpan);
        } else {
            var cancelBtn = document.createElement('a');
            cancelBtn.href = 'javascript:void(0)';
            cancelBtn.className = 'op-link danger';
            cancelBtn.innerText = '取消管理员';
            cancelBtn.onclick = function () { cancelAdmin(u); };
            tdOp.appendChild(cancelBtn);
        }
        tr.appendChild(tdOp);
        tbody.appendChild(tr);
    });
    updateAdminPager();
}

function updateAdminPager() {
    var pages = Math.max(1, Math.ceil(A_TOTAL / A_PAGE_SIZE));
    if (A_PAGE > pages) A_PAGE = pages;
    document.getElementById('aPageInfo').innerText = '第 ' + A_PAGE + ' / ' + pages + ' 页，共 ' + A_TOTAL + ' 条';
    document.getElementById('aPrevBtn').disabled = A_PAGE <= 1;
    document.getElementById('aNextBtn').disabled = A_PAGE >= pages;
}

function aPrevPage() {
    if (A_PAGE <= 1) return;
    A_PAGE--;
    loadAdmins();
}

function aNextPage() {
    var pages = Math.max(1, Math.ceil(A_TOTAL / A_PAGE_SIZE));
    if (A_PAGE >= pages) return;
    A_PAGE++;
    loadAdmins();
}

function openAdd() {
    document.getElementById('modalMode').value = 'teacher-add';
    document.getElementById('modalTitle').innerText = '新增教师';
    document.getElementById('editId').value = '';
    document.getElementById('formUsername').value = '';
    document.getElementById('formUsername').disabled = false;
    document.getElementById('formName').value = '';
    document.getElementById('formPassword').value = '';
    document.getElementById('pwdWrap').style.display = '';
    document.getElementById('formErr').innerText = '';
    showModal();
}

function openEdit(u) {
    document.getElementById('modalMode').value = 'teacher-edit';
    document.getElementById('modalTitle').innerText = '编辑教师';
    document.getElementById('editId').value = u.id;
    document.getElementById('formUsername').value = u.username == null ? '' : u.username;
    document.getElementById('formName').value = u.name == null ? '' : u.name;
    document.getElementById('formPassword').value = '';
    document.getElementById('pwdWrap').style.display = 'none';
    document.getElementById('formErr').innerText = '';
    showModal();
}

function openAddAdmin() {
    document.getElementById('modalMode').value = 'admin-add';
    document.getElementById('modalTitle').innerText = '新增管理员';
    document.getElementById('editId').value = '';
    document.getElementById('formUsername').value = '';
    document.getElementById('formUsername').disabled = false;
    document.getElementById('formName').value = '';
    document.getElementById('formPassword').value = '';
    document.getElementById('pwdWrap').style.display = '';
    document.getElementById('formErr').innerText = '';
    showModal();
}

function showModal() {
    if (!modalObj) {
        modalObj = new bootstrap.Modal(document.getElementById('teacherModal'));
    }
    modalObj.show();
}

function hideModal() {
    if (modalObj) modalObj.hide();
}

function submitForm() {
    var mode = document.getElementById('modalMode').value;
    var id = document.getElementById('editId').value;
    var username = document.getElementById('formUsername').value.trim();
    var name = document.getElementById('formName').value.trim();
    var password = document.getElementById('formPassword').value.trim();
    var errBox = document.getElementById('formErr');

    if (!username) { errBox.innerText = '请填写工号'; return; }
    if (!name) { errBox.innerText = '请填写姓名'; return; }
    errBox.innerText = '';

    var btn = document.getElementById('modalSaveBtn');
    btn.disabled = true;

    var url = '/api/admin/addTeacher';
    if (mode === 'teacher-edit') url = '/api/admin/updateTeacher';
    if (mode === 'admin-add') url = '/api/admin/addAdmin';

    var params = { username: username, name: name, password: password };
    if (mode === 'teacher-edit') params.id = id;

    apiPost(url, params).then(function (res) {
        btn.disabled = false;
        if (!res || res.code !== 200) {
            errBox.innerText = res && res.msg ? res.msg : '保存失败';
            return;
        }
        hideModal();
        toastMsg(res.msg || '保存成功', true);
        setOpState(res.msg || '保存成功', '#16a34a');
        if (mode === 'admin-add') {
            A_PAGE = 1;
            loadAdmins();
            loadTeachers();
            return;
        }
        if (mode === 'teacher-add') {
            document.getElementById('keyword').value = '';
            KEYWORD = '';
            PAGE = 1;
        }
        loadTeachers();
        loadAdmins();
    }).catch(function () {
        btn.disabled = false;
        errBox.innerText = '网络异常，请重试';
    });
}

function setAdmin(u) {
    if (!confirm('确认将「' + (u.name || u.username) + '」设为管理员？')) return;
    apiPost('/api/admin/setAdmin', { id: u.id, isAdmin: 1 }).then(function (res) {
        if (!res || res.code !== 200) {
            toastMsg(res && res.msg ? res.msg : '操作失败', false);
            return;
        }
        toastMsg(res.msg || '已设为管理员', true);
        setOpState(res.msg || '已设为管理员', '#16a34a');
        loadTeachers();
        loadAdmins();
    }).catch(function () { toastMsg('网络异常，请重试', false); });
}

function cancelAdmin(u) {
    if (!confirm('确认取消「' + (u.name || u.username) + '」的管理员身份？')) return;
    apiPost('/api/admin/removeAdmin', { id: u.id }).then(function (res) {
        if (!res || res.code !== 200) {
            toastMsg(res && res.msg ? res.msg : '操作失败', false);
            return;
        }
        toastMsg(res.msg || '已取消管理员身份', true);
        setOpState(res.msg || '已取消管理员身份', '#16a34a');
        loadTeachers();
        loadAdmins();
    }).catch(function () { toastMsg('网络异常，请重试', false); });
}

function removeTeacher(u, confirmed) {
    if (!confirmed) {
        if (!confirm('确认删除教师「' + (u.name || u.username) + '」的账号？')) return;
    }
    var params = { id: u.id };
    if (confirmed) params.confirm = '1';
    apiPost('/api/admin/deleteTeacher', params).then(function (res) {
        if (res && res.code === 200) {
            toastMsg(res.msg || '删除成功', true);
            setOpState(res.msg || '删除成功', '#16a34a');
            loadTeachers();
            loadAdmins();
            return;
        }
        if (res && res.data && res.data.needConfirm) {
            var count = res.data.examCount == null ? 0 : res.data.examCount;
            if (confirm('该教师有 ' + count + ' 场关联考试，删除账号后考试仍保留但不再归属该教师，确认继续删除？')) {
                removeTeacher(u, true);
            }
            return;
        }
        toastMsg(res && res.msg ? res.msg : '删除失败', false);
    }).catch(function () { toastMsg('网络异常，请重试', false); });
}

loadTeachers();
loadAdmins();
</script>
</body>
</html>