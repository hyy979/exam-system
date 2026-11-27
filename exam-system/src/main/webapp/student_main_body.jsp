<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ page import="com.henu.exam.entity.User" %>
<%@ include file="WEB-INF/exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();

    String examName = (String) request.getAttribute("examName");
    String examTime = (String) request.getAttribute("examTime");
    String examDuration = (String) request.getAttribute("examDuration");
    String examStatus = (String) request.getAttribute("examStatus");
    String paperName = (String) request.getAttribute("paperName");
    if (examName == null || examName.trim().isEmpty()) examName = "本场考试";
    if (examTime == null || examTime.trim().isEmpty()) examTime = "以监考教师通知为准";
    if (examDuration == null || examDuration.trim().isEmpty()) examDuration = "以监考教师通知为准";
    if (examStatus == null) examStatus = "未开始";
    if (paperName == null) paperName = "";

    List<Map<String, String>> notices = (List<Map<String, String>>) request.getAttribute("noticeList");
    if (notices == null) notices = new ArrayList<>();

    List<Map<String, String>> submissions = (List<Map<String, String>>) request.getAttribute("submissionList");
    if (submissions == null) submissions = new ArrayList<>();

    String lastSubmit = submissions.isEmpty() ? "—" : submissions.get(0).get("time");
    boolean running = "进行中".equals(examStatus);
    String title = running ? examName + " 上机考试中…" : examName;

    User loginUser = (User) session.getAttribute("loginUser");
    String stuName = loginUser == null || loginUser.getName() == null ? "" : loginUser.getName();
    String stuId = (String) session.getAttribute("stuId");
    String who = stuName.isEmpty() ? "已登录学生" : (stuId == null || stuId.trim().isEmpty() ? stuName : stuName + "（" + stuId + "）");
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        <%= title %>
        <div class="sub"><%= who %> · 考试时间 <%= examTime %> · 时长 <%= examDuration %></div>
    </div>
</div>

<div class="panel">
    <div class="panel-title">考试信息</div>
    <div class="panel-note">
        考试名称：<b><%= examName %></b>
        &nbsp;&nbsp;|&nbsp;&nbsp;考试状态：<b class="<%= running ? "st-running" : (examStatus.equals("未开始") ? "st-wait" : "st-ended") %>"><%= examStatus %></b>
        &nbsp;&nbsp;|&nbsp;&nbsp;提交状态：<b><%= submissions.isEmpty() ? "未提交" : "已提交" %></b>
        &nbsp;&nbsp;|&nbsp;&nbsp;最后提交时间：<b><%= lastSubmit %></b>
    </div>
</div>

<div class="row g-3">
    <div class="col-lg-5">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">试卷下载区</div>
            <div class="panel-note" style="margin-bottom:14px;">
                下载试卷后可在本地作答，答题完成后回到本页上传答案。<br>
                <%
                    if (!paperName.isEmpty()) {
                %>
                试卷文件：<b><%= paperName %></b>
                <%
                    } else {
                %>
                当前考试暂未上传试卷。
                <%
                    }
                %>
            </div>
            <a class="btn-blue" href="#" onclick="return downloadPaper();">下载试卷</a>
        </div>
    </div>
    <div class="col-lg-7">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">答案上传区</div>
            <form id="answerForm" onsubmit="return checkAnswer(event)">
                <input type="hidden" name="examId" value="<%= request.getParameter("examId") == null ? "" : request.getParameter("examId") %>">
                <div class="field-row">
                    <input type="file" id="answerFile" name="answerFile" accept=".pdf,.doc,.docx,.zip"
                           style="border:1px solid #dcdfe6; border-radius:8px; padding:7px 10px; background:#fff; font-size:13.5px; max-width:360px;"
                           onchange="showChosen(this)">
                    <button type="submit" class="btn-blue">上传答案</button>
                </div>
                <div class="panel-note" style="margin-top:12px; margin-bottom:0;">
                    支持 pdf / doc / docx / zip，单个文件不超过 50 MB；接口就绪后可多次上传，以最后一次提交为准。
                </div>
                <div id="chosenFile" class="panel-note" style="color:#5b63d3; display:none; margin-bottom:0;"></div>
            </form>
        </div>
    </div>
</div>

<div class="panel" style="margin-top:24px;">
    <div class="panel-title">通知公告区</div>
    <%
        if (notices.isEmpty()) {
    %>
    <div class="panel-note">暂无考试通知。</div>
    <%
        } else {
            for (Map<String, String> n : notices) {
    %>
    <div class="panel-note">· <%= n.get("content") %> <span style="color:#9ca3af;">（<%= n.get("date") %>）</span></div>
    <%
            }
        }
    %>
</div>

<div class="panel">
    <div class="panel-title">已提交文件列表</div>
    <table class="flat-table">
        <thead>
            <tr>
                <th>文件名</th>
                <th style="width:150px;">文件大小</th>
                <th style="width:220px;">上传时间</th>
            </tr>
        </thead>
        <tbody>
        <%
            if (submissions.isEmpty()) {
        %>
            <tr><td colspan="3"><div class="empty-tip">暂无已上传文件</div></td></tr>
        <%
            } else {
                for (Map<String, String> s : submissions) {
        %>
            <tr>
                <td><%= s.get("fileName") %></td>
                <td><%= s.get("size") %></td>
                <td><%= s.get("time") %></td>
            </tr>
        <%
                }
            }
        %>
        </tbody>
    </table>
</div>

<div style="margin-bottom:30px;">
    <a class="btn-plain" href="<%= ctx %>/student_list_exam.jsp">查看考试列表</a>
    <a class="btn-plain ms-2" href="<%= ctx %>/student_submit_record.jsp">查看提交</a>
</div>

<script>
    function showChosen(input) {
        var box = document.getElementById("chosenFile");
        if (input.files && input.files.length > 0) {
            var f = input.files[0];
            box.style.display = "block";
            box.innerHTML = "已选择：" + f.name + "（" + (f.size / 1024 / 1024).toFixed(2) + " MB）";
        } else {
            box.style.display = "none";
        }
    }

    function downloadPaper() {
        alert("试卷下载接口待接入，接入后由后端返回试卷文件");
        return false;
    }

    function checkAnswer(e) {
        e.preventDefault();
        var input = document.getElementById("answerFile");
        if (!input.files || input.files.length === 0) {
            alert("请先选择要上传的答案文件");
            return false;
        }
        var f = input.files[0];
        var name = f.name.toLowerCase();
        if (!(name.endsWith(".pdf") || name.endsWith(".doc") || name.endsWith(".docx") || name.endsWith(".zip"))) {
            alert("只支持 pdf / doc / docx / zip 格式");
            return false;
        }
        if (f.size > 50 * 1024 * 1024) {
            alert("文件不能超过 50 MB");
            return false;
        }
        alert("答案上传接口待后端就绪后对接；当前仅完成格式与大小校验，未提交任何数据");
        return false;
    }
</script>
