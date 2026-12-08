<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    String examId = request.getParameter("id");
    boolean isEdit = examId != null && !examId.trim().isEmpty();
    String title = isEdit ? "编辑考试" : "新建考试";
%>
<style>
    .page-head{ display:flex; justify-content:space-between; align-items:center; margin-bottom:22px; flex-wrap:wrap; gap:12px; }
    .page-head h2{ font-size:22px; font-weight:600; color:#1f2937; margin:0; }
    .page-head .sub{ font-size:13px; color:#9ca3af; margin-top:6px; }

    .form-card{ background:#fff; border-radius:18px; box-shadow:0 8px 28px rgba(102,126,234,.10); border:1px solid #eef0ff; overflow:hidden; }
    .form-sec{ padding:26px 32px; border-bottom:1px solid #f6f7fb; }
    .form-sec:last-of-type{ border-bottom:none; }
    .sec-title{ font-size:15px; font-weight:600; color:#1f2937; margin-bottom:20px; padding-left:12px; border-left:4px solid #6366f1; line-height:1; }
    .form-label{ font-size:13.5px; color:#6b7280; margin-bottom:8px; }
    .form-control{ border-radius:10px; border:1px solid #e5e7eb; padding:11px 14px; font-size:14px; background:#fafbff; }
    .form-control:focus{ border-color:#6366f1; background:#fff; box-shadow:0 0 0 4px rgba(99,102,241,.1); }
    .form-footer{ padding:22px 32px; background:#fbfbff; display:flex; justify-content:flex-end; gap:12px; }
</style>

<div class="page-head">
    <div>
        <h2 id="pageTitle"><%= title %></h2>
        <div class="sub" id="pageSub"><%= isEdit ? "考试编号 #" + examId + " · 修改后记得保存" : "填写考试基本信息，带 * 为必填项" %></div>
    </div>
    <a href="<%= request.getContextPath() %>/teacher_exam_list.jsp" class="btn btn-outline-secondary btn-sm" style="padding:8px 18px;">返回列表</a>
</div>

<form onsubmit="return submitExam(event)">
    <div class="form-card">
        <div class="form-sec">
            <div class="sec-title">基本信息</div>
            <div class="mb-4">
                <label class="form-label" for="examName">考试名称 *</label>
                <input type="text" class="form-control" id="examName" name="examName"
                       placeholder="例如：2026 年秋季学期《工程项目》上机考试">
            </div>
            <input type="hidden" id="examId" value="<%= isEdit ? examId : "" %>">
        </div>

        <div class="form-sec">
            <div class="sec-title">考试时间</div>
            <div class="row">
                <div class="col-md-6 mb-3 mb-md-0">
                    <label class="form-label" for="startTime">开始时间 *</label>
                    <input type="datetime-local" class="form-control" id="startTime" name="startTime">
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="duration">考试时长（分钟）*</label>
                    <input type="number" class="form-control" id="duration" name="duration" min="1" max="600" placeholder="120">
                </div>
            </div>
        </div>

        <div class="form-sec">
            <div class="sec-title">考试设置</div>
            <div class="form-check">
                <input class="form-check-input" type="checkbox" id="autoStart" name="autoStart">
                <label class="form-check-label" for="autoStart" style="font-size:14px; color:#4b5575;">
                    是否自动开启（到开始时间后由系统自动开启考试）
                </label>
            </div>
        </div>

        <div class="form-sec">
            <div class="sec-title">考试说明</div>
            <textarea class="form-control" id="description" name="description" rows="3"
                      placeholder="填写考试注意事项、允许使用的资料等"></textarea>
        </div>

        <div class="form-sec" id="paperSec">
            <div class="sec-title">试卷</div>
            <div class="mb-3">
                <div class="form-label">当前试卷</div>
                <div id="paperCurrent" style="font-size:14px;color:#374151;">加载中…</div>
            </div>
            <div id="paperUploadBox" style="display:none;">
                <div class="mb-3">
                    <label class="form-label" for="paperInput">上传 / 替换试卷</label>
                    <input type="file" class="form-control" id="paperInput">
                    <div id="paperHint" style="font-size:12.5px;color:#9ca3af;margin-top:8px;">单个文件不超过 50MB；禁止 .exe / .sh / .bat / .jsp / .php</div>
                </div>
                <button type="button" class="btn btn-primary" id="paperUploadBtn" style="padding:9px 22px;margin-top:0;" onclick="uploadPaper()">上传试卷</button>
                <span id="paperMsg" style="margin-left:12px;font-size:13px;color:#6b7280;"></span>
            </div>
            <div id="paperReadonly" style="display:none;font-size:13px;color:#9ca3af;">仅「未开始」的考试可上传或替换试卷。</div>
        </div>

        <div class="form-footer">
            <a href="<%= request.getContextPath() %>/teacher_exam_list.jsp" class="btn btn-outline-secondary" style="padding:11px 28px;">取消</a>
            <button type="submit" class="btn btn-primary" style="padding:11px 28px;margin-top:0;">保存考试信息</button>
        </div>
    </div>
</form>

<script>
    var CTX = '<%= request.getContextPath() %>';
    var IS_EDIT = <%= isEdit ? "true" : "false" %>;
    var EXAM_ID = '<%= isEdit ? examId : "" %>';
    var JUST_CREATED = false;

    function loadExam() {
        if (!IS_EDIT) {
            document.getElementById('paperCurrent').innerHTML = '未上传（选择文件后点「上传试卷」，系统会先保存考试）';
            document.getElementById('paperUploadBox').style.display = '';
            document.getElementById('paperReadonly').style.display = 'none';
            return;
        }
        document.getElementById('paperSec').style.display = '';
        var found = false;
        fetch(CTX + '/api/exam/list')
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res && res.code === 401) { location.href = CTX + '/teacher_login.jsp'; return; }
                if (!res || res.code !== 200) { paperLoadFail('加载失败，请刷新重试'); return; }
                var list = res.data || [];
                for (var i = 0; i < list.length; i++) {
                    if (String(list[i].id) === String(EXAM_ID)) {
                        var e = list[i];
                        document.getElementById('examName').value = e.name || '';
                        document.getElementById('startTime').value = e.startTime ? String(e.startTime).substring(0, 16) : '';
                        document.getElementById('duration').value = e.duration || '';
                        document.getElementById('description').value = e.description || '';
                        document.getElementById('autoStart').checked = e.autoStart === 1;
                        applyPaper(e.paperFile, e.status);
                        found = true;
                        break;
                    }
                }
                if (!found) { paperLoadFail('未找到该考试，请刷新重试'); }
            })
            .catch(function () { paperLoadFail('加载失败，请刷新重试'); });
    }

    function submitExam(e) {
        e.preventDefault();
        var name = document.getElementById('examName').value.trim();
        var start = document.getElementById('startTime').value;
        var duration = document.getElementById('duration').value;
        if (!name) { alert('请填写考试名称'); return false; }
        if (!start) { alert('请选择开始时间'); return false; }
        if (!duration || Number(duration) <= 0) { alert('考试时长必须大于 0'); return false; }

        var body = new URLSearchParams();
        body.append('name', name);
        body.append('startTime', start.replace('T', ' '));
        body.append('duration', duration);
        body.append('autoStart', document.getElementById('autoStart').checked ? '1' : '0');
        body.append('description', document.getElementById('description').value.trim());
        if (IS_EDIT) { body.append('id', EXAM_ID); }

        var url = IS_EDIT ? '/api/exam/edit' : '/api/exam/add';
        fetch(CTX + url, { method: 'POST', body: body })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 401) { location.href = CTX + '/teacher_login.jsp'; return; }
                alert(res.msg || '保存失败');
                if (res.code === 200) { location.href = CTX + '/teacher_exam_list.jsp'; }
            })
            .catch(function () { alert('请求失败，请稍后重试'); });
        return false;
    }

    function paperEsc(s) {
        return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
            return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
        });
    }

    function paperSize(bytes) {
        if (bytes >= 1024 * 1024) return (bytes / 1024 / 1024).toFixed(1) + ' MB';
        return Math.max(1, Math.round(bytes / 1024)) + ' KB';
    }

    function resetPaperHint() {
        var hint = document.getElementById('paperHint');
        hint.style.color = '#9ca3af';
        hint.innerHTML = '单个文件不超过 50MB；禁止 .exe / .sh / .bat / .jsp / .php';
    }

    function paperLoadFail(text) {
        document.getElementById('paperCurrent').innerHTML = '<span style="color:#dc2626;">' + paperEsc(text) + '</span>';
        document.getElementById('paperUploadBox').style.display = 'none';
        document.getElementById('paperReadonly').style.display = 'none';
    }

    function applyPaper(name, status) {
        var current = document.getElementById('paperCurrent');
        var uploadBox = document.getElementById('paperUploadBox');
        var readonlyTip = document.getElementById('paperReadonly');
        if (name) {
            current.innerHTML = paperEsc(name) + ' <a href="' + CTX + '/api/exam/downloadPaper?examId=' + encodeURIComponent(EXAM_ID) + '" style="margin-left:12px;">下载查看</a>';
        } else {
            current.innerHTML = '未上传';
        }
        if (Number(status) === 0) {
            uploadBox.style.display = '';
            readonlyTip.style.display = 'none';
        } else {
            uploadBox.style.display = 'none';
            readonlyTip.style.display = '';
        }
    }

    function createExamForUpload() {
        var name = document.getElementById('examName').value.trim();
        var start = document.getElementById('startTime').value;
        var duration = document.getElementById('duration').value;
        if (!name) { alert('请先填写考试名称'); return; }
        if (!start) { alert('请先选择开始时间'); return; }
        if (!duration || Number(duration) <= 0) { alert('考试时长必须大于 0'); return; }

        var body = new URLSearchParams();
        body.append('name', name);
        body.append('startTime', start.replace('T', ' '));
        body.append('duration', duration);
        body.append('autoStart', document.getElementById('autoStart').checked ? '1' : '0');
        body.append('description', document.getElementById('description').value.trim());

        var msg = document.getElementById('paperMsg');
        var btn = document.getElementById('paperUploadBtn');
        btn.disabled = true;
        msg.style.color = '#6b7280';
        msg.innerHTML = '正在保存考试…';
        fetch(CTX + '/api/exam/add', { method: 'POST', body: body })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 401) { location.href = CTX + '/teacher_login.jsp'; return; }
                if (res.code !== 200 || !res.data) {
                    btn.disabled = false;
                    msg.style.color = '#dc2626';
                    msg.innerHTML = (res && res.msg) ? res.msg : '保存考试失败';
                    return;
                }
                EXAM_ID = String(res.data);
                IS_EDIT = true;
                JUST_CREATED = true;
                history.replaceState(null, '', CTX + '/teacher_exam_edit.jsp?id=' + EXAM_ID);
                var t = document.getElementById('pageTitle');
                if (t) { t.textContent = '编辑考试'; }
                var sub = document.getElementById('pageSub');
                if (sub) { sub.textContent = '考试编号 #' + EXAM_ID + ' · 修改后记得保存'; }
                btn.disabled = false;
                uploadPaper();
            })
            .catch(function () {
                btn.disabled = false;
                msg.style.color = '#dc2626';
                msg.innerHTML = '网络异常，请稍后重试';
            });
    }

    function uploadPaper() {
        var input = document.getElementById('paperInput');
        var msg = document.getElementById('paperMsg');
        var btn = document.getElementById('paperUploadBtn');
        if (!input.files || input.files.length === 0) {
            alert('请先选择文件');
            return;
        }
        var file = input.files[0];
        if (file.size > 50 * 1024 * 1024) {
            alert('文件大小不能超过 50MB');
            return;
        }
        if (!EXAM_ID) {
            createExamForUpload();
            return;
        }
        var data = new FormData();
        data.append('examId', EXAM_ID);
        data.append('file', file);
        btn.disabled = true;
        msg.style.color = '#6b7280';
        msg.innerHTML = '正在上传 0%';
        var xhr = new XMLHttpRequest();
        xhr.open('POST', CTX + '/api/exam/uploadPaper');
        xhr.upload.onprogress = function (ev) {
            if (ev.lengthComputable && ev.total > 0) {
                msg.innerHTML = '正在上传 ' + Math.round(ev.loaded * 100 / ev.total) + '%';
            }
        };
        xhr.onload = function () {
            btn.disabled = false;
            var res = null;
            try { res = JSON.parse(xhr.responseText); } catch (err) { res = null; }
            if (res && res.code === 200) {
                JUST_CREATED = false;
                applyPaper(file.name, 0);
                msg.style.color = '#16a34a';
                msg.innerHTML = '上传成功（' + paperSize(file.size) + '）';
                input.value = '';
                resetPaperHint();
            } else {
                msg.style.color = '#dc2626';
                msg.innerHTML = (res && res.msg) ? res.msg : '上传失败，请稍后重试';
                if (JUST_CREATED) {
                    alert((res && res.msg) ? res.msg : '上传失败，请在编辑页重新上传');
                    location.href = CTX + '/teacher_exam_edit.jsp?id=' + EXAM_ID;
                }
            }
        };
        xhr.onerror = function () {
            btn.disabled = false;
            msg.style.color = '#dc2626';
            msg.innerHTML = '网络异常，请稍后重试';
            if (JUST_CREATED) {
                alert('网络异常，请在编辑页重新上传');
                location.href = CTX + '/teacher_exam_edit.jsp?id=' + EXAM_ID;
            }
        };
        xhr.send(data);
    }

    document.getElementById('paperInput').addEventListener('change', function () {
        var hint = document.getElementById('paperHint');
        var f = this.files && this.files[0];
        if (!f) { resetPaperHint(); return; }
        if (f.size > 50 * 1024 * 1024) {
            hint.style.color = '#dc2626';
            hint.innerHTML = '已选 ' + paperSize(f.size) + '，超过 50MB，请重新选择';
        } else {
            hint.style.color = '#6b7280';
            hint.innerHTML = '已选：' + paperEsc(f.name) + '（' + paperSize(f.size) + '）';
        }
    });

    loadExam();
</script>
