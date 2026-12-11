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
        查看提交
        <div class="sub">共 <span id="recordCount">0</span> 条提交记录 · 成绩由教师在考试结束后录入</div>
    </div>
</div>

<div id="pageTip" class="alert alert-warning py-2" style="display:none; font-size:13.5px;"></div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">已上传文件列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th>考试名称</th>
                <th>文件名</th>
                <th style="width:120px;">文件大小</th>
                <th style="width:190px;">上传时间</th>
                <th style="width:110px;">操作</th>
            </tr>
        </thead>
        <tbody id="recordBody">
            <tr><td colspan="5"><div class="empty-tip">正在加载提交记录…</div></td></tr>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">下载按钮获取的是本人在该场考试最后一次提交的文件。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
    <a class="btn-plain ms-2" href="student_list_exam.jsp">查看考试列表</a>
</div>

<script>
    var CTX = '<%= ctx %>';
    var EXAM_ID = '<%= examId %>';

    function esc(s) {
        return String(s == null ? '' : s)
            .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
    }

    function showTip(text) {
        var box = document.getElementById('pageTip');
        box.innerText = text;
        box.style.display = 'block';
    }

    function fmtTime(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').substring(0, 16);
    }

    function sizeText(bytes) {
        var n = Number(bytes);
        if (!n || n <= 0) return '—';
        if (n < 1024) return n + ' B';
        if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
        return (n / 1024 / 1024).toFixed(2) + ' MB';
    }

    function empty(text) {
        document.getElementById('recordBody').innerHTML =
            '<tr><td colspan="5"><div class="empty-tip">' + esc(text) + '</div></td></tr>';
        document.getElementById('recordCount').innerText = '0';
    }

    function getJson(url) {
        return fetch(url, { credentials: 'same-origin' }).then(function (r) {
            if (r.status === 404) return { missing: true };
            return r.json();
        });
    }

    function loadByExam(examId, examName) {
        return getJson(CTX + '/api/student/submissions?examId=' + encodeURIComponent(examId))
            .then(function (res) {
                if (res.missing) return [];
                if (res.code === 401 || res.code === 403) {
                    location.href = CTX + '/student_login.jsp';
                    return [];
                }
                if (res.code !== 200) return [];
                return (res.data || []).map(function (s) {
                    s.__examId = examId;
                    s.__examName = examName || ('考试 ' + examId);
                    return s;
                });
            })
            .catch(function () { return []; });
    }

    function render(records) {
        var tbody = document.getElementById('recordBody');
        document.getElementById('recordCount').innerText = records.length;
        if (!records.length) {
            tbody.innerHTML = '<tr><td colspan="5"><div class="empty-tip">暂无提交记录</div></td></tr>';
            return;
        }
        tbody.innerHTML = '';
        records.forEach(function (r) {
            var tr = document.createElement('tr');

            var tdExam = document.createElement('td');
            tdExam.textContent = r.__examName;
            tr.appendChild(tdExam);

            var tdName = document.createElement('td');
            tdName.textContent = r.fileName == null ? '—' : r.fileName;
            tr.appendChild(tdName);

            var tdSize = document.createElement('td');
            tdSize.textContent = sizeText(r.fileSize);
            tr.appendChild(tdSize);

            var tdTime = document.createElement('td');
            tdTime.textContent = fmtTime(r.submitTime);
            tr.appendChild(tdTime);

            var tdOps = document.createElement('td');
            var btn = document.createElement('a');
            btn.className = 'btn-mini';
            btn.href = 'javascript:void(0)';
            btn.innerText = '下载';
            btn.onclick = function () { downloadMyFile(r.__examId, btn); };
            tdOps.appendChild(btn);
            tr.appendChild(tdOps);

            tbody.appendChild(tr);
        });
    }

    function load() {
        if (EXAM_ID) {
            getJson(CTX + '/api/student/myExams').then(function (res) {
                var name = '';
                if (!res.missing && res.code === 200) {
                    (res.data || []).forEach(function (e) {
                        if (String(e.id) === String(EXAM_ID)) name = e.name;
                    });
                }
                return loadByExam(EXAM_ID, name);
            }).then(function (records) {
                if (!records.length) {
                    empty('本场考试暂无提交记录');
                    return;
                }
                render(records);
            }).catch(function () { empty('提交记录加载失败，请稍后重试'); });
            return;
        }

        getJson(CTX + '/api/student/myExams').then(function (res) {
            if (res.missing) {
                empty('提交记录接口尚未上线，暂时无法展示');
                return;
            }
            if (res.code === 401 || res.code === 403) {
                location.href = CTX + '/student_login.jsp';
                return;
            }
            if (res.code !== 200) {
                empty(res.msg || '考试列表加载失败');
                return;
            }
            var exams = res.data || [];
            if (!exams.length) {
                empty('暂无提交记录');
                return;
            }
            Promise.all(exams.map(function (e) { return loadByExam(e.id, e.name); })).then(function (groups) {
                var all = [];
                groups.forEach(function (g) { all = all.concat(g); });
                all.sort(function (a, b) {
                    return String(b.submitTime || '').localeCompare(String(a.submitTime || ''));
                });
                render(all);
            });
        }).catch(function () { empty('提交记录加载失败，请稍后重试'); });
    }

    function downloadMyFile(examId, btn) {
        btn.innerText = '下载中…';
        btn.style.pointerEvents = 'none';
        fetch(CTX + '/api/student/downloadMyFile?examId=' + encodeURIComponent(examId), { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 404) {
                    showTip('下载接口（/api/student/downloadMyFile）尚未上线');
                    return;
                }
                var ct = r.headers.get('content-type') || '';
                if (ct.indexOf('application/json') >= 0) {
                    return r.json().then(function (res) { showTip(res.msg || '下载失败'); });
                }
                if (!r.ok) { showTip('下载失败'); return; }
                var name = parseFileName(r.headers.get('content-disposition')) || ('答卷_' + examId);
                return r.blob().then(function (blob) { saveBlob(blob, name); });
            })
            .catch(function () { showTip('下载失败，请稍后重试'); })
            .finally(function () {
                btn.innerText = '下载';
                btn.style.pointerEvents = '';
            });
    }

    function parseFileName(disposition) {
        if (!disposition) return '';
        var m = disposition.match(/filename\*=UTF-8''([^;]+)/i);
        if (m) { try { return decodeURIComponent(m[1]); } catch (e) { } }
        m = disposition.match(/filename="?([^";]+)"?/i);
        if (m) { try { return decodeURIComponent(m[1]); } catch (e) { return m[1]; } }
        return '';
    }

    function saveBlob(blob, name) {
        var url = URL.createObjectURL(blob);
        var a = document.createElement('a');
        a.href = url;
        a.download = name;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        setTimeout(function () { URL.revokeObjectURL(url); }, 2000);
    }

    load();
</script>
