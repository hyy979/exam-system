<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.*" %>
<%@ include file="exam_ui.jsp" %>
<%
    String ctx = request.getContextPath();

    String examId = request.getParameter("examId");
    if (examId == null || examId.trim().isEmpty()) examId = "1";

    Map<String, String> exam = (Map<String, String>) request.getAttribute("exam");
    if (exam == null) {
        exam = new HashMap<>();
        exam.put("id", examId);
        exam.put("name", "Python考试");
        exam.put("time", "2026-11-17 09:00 ~ 11:00");
        exam.put("duration", "120 分钟");
    }

    List<Map<String, String>> noticeList = (List<Map<String, String>>) request.getAttribute("noticeList");
    if (noticeList == null) {
        noticeList = new ArrayList<>();
        Map<String, String> n1 = new HashMap<>();
        n1.put("content", "请提前 15 分钟到达考场，考试期间请勿刷新页面。");
        n1.put("date", "2026-11-15 10:00");
        noticeList.add(n1);
    }

    List<Map<String, String>> submissionList = (List<Map<String, String>>) request.getAttribute("submissionList");
    if (submissionList == null) {
        submissionList = new ArrayList<>();
    }

    String remainMinutes = (String) request.getAttribute("remainMinutes");
    String stuName = (String) session.getAttribute("stuName");
    String stuId = (String) session.getAttribute("stuId");
    boolean logged = stuName != null && !stuName.trim().isEmpty()
            && stuId != null && !stuId.trim().isEmpty();
    String who = logged ? stuName + "（" + stuId + "）" : "未登录";
%>

<div class="page-title-bar">
    <div class="page-avatar">🎓</div>
    <div class="page-title">
        <%= exam.get("name") %> 上机考试中…
        <div class="sub"><%= who %> · <%= exam.get("time") %> · 剩余 <%= remainMinutes == null || remainMinutes.isEmpty() ? "以监考教师通知为准" : remainMinutes + " 分钟" %></div>
    </div>
</div>

<div class="row g-3">
    <div class="col-lg-5">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">试卷下载</div>
            <div class="panel-note" style="margin-bottom:14px;">下载试卷后可在本地答题，答题完成后回到本页上传答案。</div>
            <a class="btn-blue" href="#" onclick="return downloadPaper();">下载试卷</a>
        </div>
    </div>
    <div class="col-lg-7">
        <div class="panel" style="margin-bottom:0; height:100%;">
            <div class="panel-title">答案上传</div>
            <form id="answerForm" action="<%= ctx %>/student_main.jsp" method="post" enctype="multipart/form-data" onsubmit="return checkAnswer(event)">
                <input type="hidden" name="examId" value="<%= exam.get("id") %>">
                <div class="field-row">
                    <input type="file" id="answerFile" name="answerFile" accept=".pdf,.doc,.docx,.zip"
                           style="border:1px solid #dcdfe6; border-radius:4px; padding:7px 10px; background:#fff; font-size:13.5px; max-width:360px;"
                           onchange="showChosen(this)">
                    <button type="submit" class="btn-blue">上传</button>
                </div>
                <div class="panel-note" style="margin-top:12px;">
                    支持 pdf / doc / docx / zip，单个文件不超过 50 MB；可多次上传，以最后一次提交为准。
                </div>
                <div id="chosenFile" class="panel-note" style="color:#0f9d58; display:none;"></div>
            </form>
        </div>
    </div>
</div>

<div style="margin-top:26px;">
    <div class="panel" style="margin-bottom:0;">
        <div class="panel-title">已上传文件列表</div>
        <table class="flat-table" id="submitTable">
            <thead>
                <tr>
                    <th>文件名</th>
                    <th style="width:150px;">文件大小</th>
                    <th style="width:220px;">上传时间</th>
                </tr>
            </thead>
            <tbody>
            <%
                if (submissionList.isEmpty()) {
            %>
                <tr><td colspan="3"><div class="empty-tip">暂无已上传文件，请先上传答案</div></td></tr>
            <%
                } else {
                    for (Map<String, String> s : submissionList) {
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
        <div class="panel-note" style="margin-top:12px;">
            提交状态：<b id="sendStatus"><%= submissionList.isEmpty() ? "未提交" : "已提交" %></b>
            &nbsp;&nbsp;最后提交时间：<b id="lastTime"><%= submissionList.isEmpty() ? "—" : submissionList.get(0).get("time") %></b>
        </div>
    </div>
</div>

<div class="panel" style="margin-top:24px;">
    <div class="panel-title">考试通知</div>
    <%
        for (Map<String, String> n : noticeList) {
    %>
    <div class="panel-note">· <%= n.get("content") %> <span style="color:#9ca3af;">（<%= n.get("date") %>）</span></div>
    <%
        }
    %>
</div>

<div style="margin-bottom:30px;">
    <a class="btn-plain" href="student_main.jsp">返回学生主页</a>
    <a class="btn-plain ms-2" href="student_submit_record.jsp">查看提交</a>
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
        alert("演示环境：试卷下载由后端接口提供，教师上传试卷后即可下载");
        return false;
    }

    function checkAnswer(e) {
        var input = document.getElementById("answerFile");
        if (!input.files || input.files.length === 0) {
            alert("请先选择要上传的答案文件");
            e.preventDefault();
            return false;
        }
        var f = input.files[0];
        var name = f.name.toLowerCase();
        if (!(name.endsWith(".pdf") || name.endsWith(".doc") || name.endsWith(".docx") || name.endsWith(".zip"))) {
            alert("只支持 pdf / doc / docx / zip 格式");
            e.preventDefault();
            return false;
        }
        if (f.size > 50 * 1024 * 1024) {
            alert("文件不能超过 50 MB");
            e.preventDefault();
            return false;
        }

        e.preventDefault();
        var now = new Date();
        var pad = function (n) { return n < 10 ? "0" + n : n; };
        var timeStr = now.getFullYear() + "-" + pad(now.getMonth() + 1) + "-" + pad(now.getDate())
            + " " + pad(now.getHours()) + ":" + pad(now.getMinutes());

        var tbody = document.querySelector("#submitTable tbody");
        if (tbody.querySelector(".empty-tip")) {
            tbody.innerHTML = "";
        }
        var tr = document.createElement("tr");
        tr.innerHTML = "<td>" + f.name + "</td><td>" + (f.size / 1024 / 1024).toFixed(2) + " MB</td><td>" + timeStr + "</td>";
        tbody.insertBefore(tr, tbody.firstChild);

        document.getElementById("sendStatus").innerText = "已提交";
        document.getElementById("lastTime").innerText = timeStr;
        alert("演示环境：已记录到「已上传文件列表」，接入后端后由上传接口真实保存文件");
        return false;
    }
</script>
