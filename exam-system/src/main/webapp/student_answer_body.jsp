<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ page import="com.henu.exam.entity.User" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
    String examId = request.getParameter("examId");
    if (examId == null) examId = "";

    User answerUser = (User) session.getAttribute("loginUser");
    String answerName = (answerUser == null || answerUser.getName() == null) ? "" : answerUser.getName();
    String answerNo = session.getAttribute("stuNo") == null ? "" : String.valueOf(session.getAttribute("stuNo"));
    String answerWho = answerName.isEmpty() ? "已登录学生" : (answerNo.isEmpty() ? answerName : answerName + "（" + answerNo + "）");
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        <span id="examName">本场考试</span>
        <div class="sub"><%= answerWho %> · <span id="examTimeInfo" data-base="" data-remain="—">考试信息加载中…</span></div>
    </div>
</div>

<div id="pageTip" class="alert alert-warning py-2" style="display:none; font-size:13.5px;"></div>

<div class="row g-3">
    <div class="col-lg-5">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">试卷下载</div>
            <div class="panel-note" style="margin-bottom:14px;">下载试卷后可在本地答题，答题完成后回到本页上传答案。</div>
            <a class="btn-blue" href="javascript:void(0)" id="paperBtn" onclick="downloadPaper()">下载试卷</a>
        </div>
    </div>
    <div class="col-lg-7">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">答案上传</div>
            <form id="answerForm" onsubmit="return submitAnswer(event)">
                <div class="field-row">
                    <input type="file" id="answerFile" name="file" accept=".pdf,.doc,.docx,.zip,.rar,.txt"
                           style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px; max-width:360px;"
                           onchange="showChosen(this)">
                    <button type="submit" class="btn-blue" id="uploadBtn">上传</button>
                </div>
                <div class="panel-note" style="margin-top:12px;">
                    支持 pdf / doc / docx / zip / rar / txt，单个文件不超过 50 MB；可多次上传，以最后一次提交为准。
                </div>
                <div id="chosenFile" class="panel-note" style="color:#0f9d58; display:none;"></div>
                <div id="uploadState" class="panel-note" style="margin-bottom:0;"></div>
            </form>
        </div>
    </div>
</div>

<div style="margin-top:26px;">
    <div class="panel" style="margin-bottom:0;">
        <div class="panel-title">已上传文件</div>
        <table class="flat-table" id="submitTable">
            <thead>
                <tr>
                    <th>文件名</th>
                    <th style="width:150px;">文件大小</th>
                    <th style="width:220px;">上传时间</th>
                </tr>
            </thead>
            <tbody id="submitBody">
                <tr><td colspan="3"><div class="empty-tip">正在加载提交记录…</div></td></tr>
            </tbody>
        </table>
        <div class="panel-note" style="margin-top:12px;">
            提交状态：<b id="sendStatus">—</b>
            &nbsp;&nbsp;最后提交时间：<b id="lastTime">—</b>
        </div>
    </div>
</div>

<div class="panel" style="margin-top:24px;">
    <div class="panel-title">考试通知</div>
    <div id="noticeBox"><div class="panel-note">正在加载通知…</div></div>
</div>

<div style="margin-bottom:30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
    <a class="btn-plain ms-2" href="student_submit_record.jsp?examId=<%= examId %>">查看提交</a>
</div>

<script>
    var CTX = '<%= ctx %>';
    var EXAM_ID = '<%= examId %>';
    var remainTimer = null;
    var noticeTimer = null;
    var uploadClosed = false;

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

    function hideTip() {
        document.getElementById('pageTip').style.display = 'none';
    }

    function showChosen(input) {
        var box = document.getElementById('chosenFile');
        if (input.files && input.files.length > 0) {
            var f = input.files[0];
            box.style.display = 'block';
            box.innerHTML = '已选择：' + esc(f.name) + '（' + (f.size / 1024 / 1024).toFixed(2) + ' MB）';
        } else {
            box.style.display = 'none';
        }
    }

    function fmtTime(v) {
        if (!v) return '';
        return String(v).replace('T', ' ').substring(0, 16);
    }

    function toDate(v) {
        if (!v) return null;
        var d = new Date(String(v).replace(' ', 'T'));
        return isNaN(d.getTime()) ? null : d;
    }

    function pad(n) {
        return n < 10 ? '0' + n : '' + n;
    }

    function renderTimeInfo() {
        var el = document.getElementById('examTimeInfo');
        var base = el.getAttribute('data-base') || '';
        var remain = el.getAttribute('data-remain') || '—';
        el.innerText = (base ? base + ' · ' : '') + '剩余 ' + remain;
    }

    function setBase(text) {
        document.getElementById('examTimeInfo').setAttribute('data-base', text);
        renderTimeInfo();
    }

    function setRemain(text) {
        document.getElementById('examTimeInfo').setAttribute('data-remain', text);
        renderTimeInfo();
    }

    function startCountdown(startTime, duration) {
        var start = toDate(startTime);
        var mins = parseInt(duration, 10);
        if (!start || !mins || mins <= 0) {
            setRemain('以监考教师通知为准');
            return;
        }
        var end = start.getTime() + mins * 60000;
        if (remainTimer) clearInterval(remainTimer);

        function tick() {
            var left = end - Date.now();
            if (left <= 0) {
                setRemain('00:00:00');
                if (remainTimer) { clearInterval(remainTimer); remainTimer = null; }
                closeUpload('考试时间已结束，已停止上传', '已结束');
                return;
            }
            var total = Math.floor(left / 1000);
            setRemain(pad(Math.floor(total / 3600)) + ':' + pad(Math.floor(total % 3600 / 60)) + ':' + pad(total % 60));
        }

        tick();
                remainTimer = setInterval(tick, 1000);
            }

            function stopCountdown(status) {
                if (remainTimer) { clearInterval(remainTimer); remainTimer = null; }
                setRemain('00:00:00');
                if (Number(status) === 0) {
                    closeUpload('本场考试尚未开始，请等待监考教师开启', '未开始');
                } else {
                    closeUpload('本场考试已结束，不能再上传答案', '已结束');
                }
            }

            function checkExamStatus() {
                if (uploadClosed) return;
                fetch(CTX + '/api/student/myExams', { credentials: 'same-origin' })
                    .then(function (r) { return r.json(); })
                    .then(function (res) {
                        if (!res || res.code !== 200) return;
                        var list = res.data || [];
                        for (var i = 0; i < list.length; i++) {
                            if (String(list[i].id) === String(EXAM_ID)) {
                                if (Number(list[i].status) !== 1) stopCountdown(list[i].status);
                                return;
                            }
                        }
                    })
                    .catch(function () { });
            }

    function closeUpload(reason, btnText) {
        if (uploadClosed) return;
        uploadClosed = true;
        var btn = document.getElementById('uploadBtn');
        var input = document.getElementById('answerFile');
        if (btn) { btn.disabled = true; btn.style.background = '#c7cbd6'; btn.innerText = btnText || '已结束'; }
        if (input) input.disabled = true;
        document.getElementById('uploadState').innerText = reason;
        showTip(reason);
    }

    function loadExamInfo() {
        fetch(CTX + '/api/student/myExams', { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 404) {
                    setBase('考试信息待同步（myExams 未上线）');
                    setRemain('以监考教师通知为准');
                    return null;
                }
                return r.json();
            })
            .then(function (res) {
                if (!res) return;
                if (res.code === 401 || res.code === 403) {
                    location.href = CTX + '/student_login.jsp';
                    return;
                }
                if (res.code !== 200) {
                    setBase(res.msg || '考试信息加载失败');
                    return;
                }
                var list = res.data || [];
                var exam = null;
                for (var i = 0; i < list.length; i++) {
                    if (String(list[i].id) === String(EXAM_ID)) { exam = list[i]; break; }
                }
                if (!exam) {
                    setBase('未找到本场考试信息');
                    return;
                }
                document.getElementById('examName').innerText = exam.name || '本场考试';
                                var info = fmtTime(exam.startTime) || '时间以监考教师通知为准';
                                if (exam.duration) info += ' · 时长 ' + exam.duration + ' 分钟';
                                setBase(info);
                                if (Number(exam.status) !== 1) {
                                    stopCountdown(exam.status);
                                    return;
                                }
                                startCountdown(exam.actualStartTime || exam.startTime, exam.duration);
            })
            .catch(function () { setBase('考试信息加载失败'); });
    }

    function paperXhrActive() {
            return window.__paperXhr != null;
        }

        function downloadPaper() {
            if (!EXAM_ID) { showTip('缺少考试ID参数'); return; }
            if (paperXhrActive()) return;

            var btn = document.getElementById('paperBtn');
            var url = CTX + '/api/student/downloadPaper?examId=' + encodeURIComponent(EXAM_ID);
            var xhr = new XMLHttpRequest();
            window.__paperXhr = xhr;
            xhr.open('GET', url, true);
            xhr.responseType = 'blob';

            btn.style.pointerEvents = 'none';
            btn.innerText = '准备下载…';

            xhr.onprogress = function (e) {
                if (e.lengthComputable && e.total > 0) {
                    var pct = Math.floor(e.loaded / e.total * 100);
                    btn.innerText = '下载中 ' + pct + '%';
                } else {
                    btn.innerText = '下载中 ' + (e.loaded / 1024 / 1024).toFixed(2) + ' MB';
                }
            };

            xhr.onload = function () {
                window.__paperXhr = null;
                btn.style.pointerEvents = '';
                btn.innerText = '下载试卷';

                var ct = xhr.getResponseHeader('content-type') || '';
                if (ct.indexOf('application/json') >= 0) {
                    var reader = new FileReader();
                    reader.onload = function () {
                        var msg = '试卷下载失败';
                        try {
                            var res = JSON.parse(reader.result);
                            if (res && res.msg) msg = res.msg;
                        } catch (err) { }
                        showTip(msg);
                    };
                    reader.readAsText(xhr.response);
                    return;
                }
                if (xhr.status !== 200) { showTip('试卷下载失败'); return; }

                var name = parseFileName(xhr.getResponseHeader('content-disposition')) || ('试卷_' + EXAM_ID);
                saveBlob(xhr.response, name);
            };

            xhr.onerror = function () {
                window.__paperXhr = null;
                btn.style.pointerEvents = '';
                btn.innerText = '下载试卷';
                showTip('试卷下载失败，请稍后重试');
            };

            xhr.onabort = xhr.onerror;
            xhr.send();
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

    function submitAnswer(e) {
        e.preventDefault();
        hideTip();
        if (uploadClosed) { showTip('考试已结束，无法提交'); return false; }
        if (!EXAM_ID) { showTip('缺少考试ID参数'); return false; }

        var input = document.getElementById('answerFile');
        if (!input.files || input.files.length === 0) {
            showTip('请先选择要上传的答案文件');
            return false;
        }
        var f = input.files[0];
        var name = f.name.toLowerCase();
        var ok = ['.pdf', '.doc', '.docx', '.zip', '.rar', '.txt'].some(function (ext) {
            return name.endsWith(ext);
        });
        if (!ok) {
            showTip('只支持 pdf / doc / docx / zip / rar / txt 格式');
            return false;
        }
        if (f.size > 50 * 1024 * 1024) {
            showTip('文件不能超过 50 MB');
            return false;
        }

        var btn = document.getElementById('uploadBtn');
        btn.disabled = true;
        btn.innerText = '上传中…';
        document.getElementById('uploadState').innerText = '正在上传：' + f.name;

        var fd = new FormData();
        fd.append('examId', EXAM_ID);
        fd.append('file', f);

        fetch(CTX + '/api/student/submit', {
            method: 'POST',
            body: fd,
            credentials: 'same-origin'
        })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                btn.disabled = false;
                btn.innerText = '上传';
                if (res.code === 200) {
                    document.getElementById('uploadState').innerText =
                        '提交成功' + (res.data && res.data.submitTime ? '：' + res.data.submitTime : '');
                    document.getElementById('chosenFile').style.display = 'none';
                    input.value = '';
                    loadSubmissions();
                    return;
                }
                if (res.code === 401) { location.href = CTX + '/student_login.jsp'; return; }
                document.getElementById('uploadState').innerText = '';
                showTip(res.msg || '提交失败，请稍后重试');
            })
            .catch(function () {
                btn.disabled = false;
                btn.innerText = '上传';
                document.getElementById('uploadState').innerText = '';
                showTip('网络异常，提交失败，请重试');
            });
        return false;
    }

    function sizeText(bytes) {
        var n = Number(bytes);
        if (!n || n <= 0) return '—';
        if (n < 1024) return n + ' B';
        if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
        return (n / 1024 / 1024).toFixed(2) + ' MB';
    }

    function loadSubmissions() {
        fetch(CTX + '/api/student/submissions?examId=' + encodeURIComponent(EXAM_ID), { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 404) {
                    document.getElementById('submitBody').innerHTML =
                        '<tr><td colspan="3"><div class="empty-tip">提交记录接口（/api/student/submissions）尚未上线</div></td></tr>';
                    return null;
                }
                return r.json();
            })
            .then(function (res) {
                if (!res) return;
                if (res.code === 401 || res.code === 403) { location.href = CTX + '/student_login.jsp'; return; }
                if (res.code !== 200) {
                    document.getElementById('submitBody').innerHTML =
                        '<tr><td colspan="3"><div class="empty-tip">' + esc(res.msg || '提交记录加载失败') + '</div></td></tr>';
                    return;
                }
                renderSubmissions(res.data || []);
            })
            .catch(function () {
                document.getElementById('submitBody').innerHTML =
                    '<tr><td colspan="3"><div class="empty-tip">提交记录加载失败</div></td></tr>';
            });
    }

    function renderSubmissions(list) {
        var tbody = document.getElementById('submitBody');
        if (!list.length) {
            tbody.innerHTML = '<tr><td colspan="3"><div class="empty-tip">暂无已上传文件，请先上传答案</div></td></tr>';
            document.getElementById('sendStatus').innerText = '未提交';
            document.getElementById('lastTime').innerText = '—';
            return;
        }
        tbody.innerHTML = '';
        list.forEach(function (s) {
            var tr = document.createElement('tr');
            var td1 = document.createElement('td');
            td1.textContent = s.fileName == null ? '—' : s.fileName;
            var td2 = document.createElement('td');
            td2.textContent = sizeText(s.fileSize);
            var td3 = document.createElement('td');
            td3.textContent = fmtTime(s.submitTime) || '—';
            tr.appendChild(td1);
            tr.appendChild(td2);
            tr.appendChild(td3);
            tbody.appendChild(tr);
        });
        document.getElementById('sendStatus').innerText = '已提交';
        document.getElementById('lastTime').innerText = fmtTime(list[0].submitTime) || '—';
    }

    function loadNotices() {
        fetch(CTX + '/api/notice/list?examId=' + encodeURIComponent(EXAM_ID), { credentials: 'same-origin' })
            .then(function (r) {
                if (r.status === 404) {
                    if (noticeTimer) { clearInterval(noticeTimer); noticeTimer = null; }
                    document.getElementById('noticeBox').innerHTML =
                        '<div class="panel-note">通知接口（/api/notice/list）尚未上线</div>';
                    return null;
                }
                return r.json();
            })
            .then(function (res) {
                if (!res) return;
                if (res.code === 401) { location.href = CTX + '/student_login.jsp'; return; }
                if (res.code !== 200) {
                    document.getElementById('noticeBox').innerHTML =
                        '<div class="panel-note">' + esc(res.msg || '通知加载失败') + '</div>';
                    return;
                }
                renderNotices(res.data || []);
            })
            .catch(function () { });
    }

    function renderNotices(list) {
        var box = document.getElementById('noticeBox');
        if (!list.length) {
            box.innerHTML = '<div class="panel-note">暂无考试通知。</div>';
            return;
        }
        box.innerHTML = '';
        list.forEach(function (n) {
            var div = document.createElement('div');
            div.className = 'panel-note';
            div.innerHTML = '· ' + esc(n.content)
                + ' <span style="color:#9ca3af;">（' + esc(fmtTime(n.createTime)) + '）</span>';
            box.appendChild(div);
        });
    }

    function ensureBound() {
        var body = new URLSearchParams();
        body.append('examId', EXAM_ID);
        return fetch(CTX + '/api/student/enterExam', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: body.toString(),
            credentials: 'same-origin'
        })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 200) return true;
                if (res.code === 401) {
                    location.href = CTX + '/student_login.jsp';
                    return false;
                }
                var msg = res.msg || '无法进入本场考试';
                showTip(msg);
                closeUpload(msg, '已被锁定');
                return false;
            })
            .catch(function () {
                showTip('进入考试校验失败，请稍后重试');
                closeUpload('进入考试校验失败', '已被锁定');
                return false;
            });
    }

    if (!EXAM_ID) {
        showTip('缺少考试ID参数，请从考试列表重新进入');
        closeUpload('未进入考试，无法上传', '未进入');
        document.getElementById('submitBody').innerHTML =
            '<tr><td colspan="3"><div class="empty-tip">缺少考试ID，无法加载提交记录</div></td></tr>';
        document.getElementById('noticeBox').innerHTML =
            '<div class="panel-note">缺少考试ID，无法加载考场通知。</div>';
    } else {
        loadExamInfo();
        loadSubmissions();
        loadNotices();
        noticeTimer = setInterval(function () { loadNotices(); checkExamStatus(); }, 10000);
        ensureBound();
    }
</script>
