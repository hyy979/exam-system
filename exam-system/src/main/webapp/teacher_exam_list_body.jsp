<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();
%>

<div class="page-title-bar" style="justify-content:space-between;">
    <div style="display:flex; align-items:center; gap:18px;">
        <div class="page-avatar">👨‍🏫</div>
        <div class="page-title">
            上机考试管理
            <div class="sub">共 <span id="examCount">0</span> 场考试 · 可新建、编辑、开启、结束、删除考试</div>
        </div>
    </div>
    <a class="btn-blue" href="<%= ctx %>/teacher_exam_edit.jsp">新建考试</a>
</div>

<div class="panel" style="margin-bottom:0;">
    <div class="panel-title">考试列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th style="width:240px;">考试名称</th>
                <th style="width:110px;">状态</th>
                <th style="width:190px;">考试时间</th>
                <th style="width:170px;">创建时间</th>
                <th class="center" style="width:90px;">自动开启</th>
                <th style="width:320px;">操作</th>
            </tr>
        </thead>
        <tbody id="examBody">
            <tr><td colspan="6"><div class="empty-tip">正在加载考试列表…</div></td></tr>
        </tbody>
    </table>
    <div class="panel-note" style="margin-top:12px;">数据来自考试列表接口；开启、结束、删除均调用后端接口，操作前有二次确认。</div>
</div>

<div style="margin:24px 0 30px;">
    <a class="btn-plain" href="<%= ctx %>/teacher_main.jsp">返回教师工作台</a>
</div>

<script>
    var CTX = '<%= ctx %>';

    function fmt(v) {
        if (!v) return '—';
        return String(v).replace('T', ' ').substring(0, 16);
    }

    function statusText(s) {
        if (s === 0) return { text: '未开始', cls: 'st-wait' };
        if (s === 1) return { text: '进行中', cls: 'st-running' };
        if (s === 2) return { text: '已结束', cls: 'st-ended' };
        return { text: '已清理', cls: 'st-ended' };
    }

    function loadExams() {
        fetch(CTX + '/api/exam/list')
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 401) { location.href = CTX + '/teacher_login.jsp'; return; }
                if (res.code !== 200) { alert(res.msg || '考试列表加载失败'); return; }
                render(res.data || []);
            })
            .catch(function () { alert('考试列表加载失败，请稍后重试'); });
    }

    function render(list) {
        var tbody = document.getElementById('examBody');
        document.getElementById('examCount').innerText = list.length;
        if (list.length === 0) {
            tbody.innerHTML = '<tr><td colspan="6"><div class="empty-tip">暂无考试，点击右上角「新建考试」创建</div></td></tr>';
            return;
        }
        var html = '';
        list.forEach(function (e) {
            var st = statusText(e.status);
            var ops = '<a class="btn-mini" href="' + CTX + '/teacher_student_list.jsp?examId=' + e.id + '">学生名单</a>';
            if (e.status === 0) {
                ops += ' <a class="btn-mini" href="' + CTX + '/teacher_exam_edit.jsp?id=' + e.id + '">编辑</a>';
                ops += ' <a class="btn-mini" href="#" onclick="return startExam(' + e.id + ',\'' + e.name.replace(/'/g, '') + '\')">开启</a>';
            }
            if (e.status === 1) {
                ops += ' <a class="btn-mini" href="#" onclick="return endExam(' + e.id + ',\'' + e.name.replace(/'/g, '') + '\')">结束</a>';
            }
            ops += ' <a class="btn-mini btn-mini-danger" href="#" onclick="return delExam(' + e.id + ',\'' + e.name.replace(/'/g, '') + '\')">删除</a>';
            html += '<tr>'
                + '<td>' + e.name + '</td>'
                + '<td><span class="status-text ' + st.cls + '">' + st.text + '</span></td>'
                + '<td>' + fmt(e.startTime) + '</td>'
                + '<td>' + fmt(e.createTime) + '</td>'
                + '<td class="center">' + (e.autoStart === 1 ? '<span class="check">✓</span>' : '') + '</td>'
                + '<td>' + ops + '</td>'
                + '</tr>';
        });
        tbody.innerHTML = html;
    }

    function post(url, id, cb) {
        var body = new URLSearchParams();
        body.append('id', id);
        fetch(CTX + url, { method: 'POST', body: body })
            .then(function (r) { return r.json(); })
            .then(function (res) {
                if (res.code === 401) { location.href = CTX + '/teacher_login.jsp'; return; }
                alert(res.msg || (res.code === 200 ? '操作成功' : '操作失败'));
                if (res.code === 200) { cb(); }
            })
            .catch(function () { alert('请求失败，请稍后重试'); });
    }

    function startExam(id, name) {
        if (!confirm('确定开启考试「' + name + '」吗？开启后学生即可进入答题。')) return false;
        post('/api/exam/start', id, loadExams);
        return false;
    }

    function endExam(id, name) {
        if (!confirm('确定结束考试「' + name + '」吗？结束后学生不能继续提交答案。')) return false;
        post('/api/exam/end', id, loadExams);
        return false;
    }

    function delExam(id, name) {
        if (!confirm('确定删除考试「' + name + '」吗？删除后不可恢复。')) return false;
        post('/api/exam/delete', id, loadExams);
        return false;
    }

    loadExams();
</script>
