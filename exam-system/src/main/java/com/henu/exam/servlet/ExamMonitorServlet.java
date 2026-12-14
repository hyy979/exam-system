package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// #36 考中监控：statistics / monitor / unbindStudent / bindList
public class ExamMonitorServlet extends HttpServlet {

    private final StudentDao studentDao = new StudentDao();
    private final LoginBindDao loginBindDao = new LoginBindDao();
    private final SubmissionDao submissionDao = new SubmissionDao();
    private final ExamDao examDao = new ExamDao();
    private static final Logger log = LogUtil.getLogger(ExamMonitorServlet.class);

    // 四个地址映射到同一个 Servlet，用路径分流
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        handle(req, resp);
    }

    private void handle(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try {
            req.setCharacterEncoding("UTF-8");
        } catch (Exception e) {
            log.error("设置请求编码失败", e);
        }

        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (!isTeacherOrAdmin(loginUser)) {
            writeJson(resp, 403, "仅教师或管理员可访问");
            return;
        }

        String path = req.getServletPath();
        try {
            if ("/api/exam/statistics".equals(path)) {
                doStatistics(req, resp);
            } else if ("/api/exam/monitor".equals(path)) {
                doMonitor(req, resp);
            } else if ("/api/exam/unbindStudent".equals(path)) {
                doUnbind(req, resp);
            } else if ("/api/exam/bindList".equals(path)) {
                doBindList(req, resp);
            } else {
                writeJson(resp, 404, "接口不存在");
            }
        } catch (NumberFormatException e) {
            writeJson(resp, 400, "参数格式不正确");
        } catch (Exception e) {
            log.error("考中监控接口异常, path={}", path, e);
            writeJson(resp, 500, "系统繁忙，请稍后重试");
        }
    }

    // 1. 统计：应考 / 已登录 / 未登录 / 已提交 / 未提交
    private void doStatistics(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        if (examId == null) {
            writeJson(resp, 400, "examId 不能为空");
            return;
        }

        Exam exam = examDao.getById(examId);
        if (exam == null) {
            writeJson(resp, 400, "考试不存在");
            return;
        }

        int shouldCount = studentDao.listByExamId(examId).size();
        int loggedInCount = loginBindDao.countStudentByExamId(examId);
        int submittedCount = submissionDao.listByExamId(examId).size();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("examId", examId);
        result.put("examName", exam.getName());
        result.put("examStatus", exam.getStatus());
        result.put("shouldCount", shouldCount);
        result.put("loggedInCount", loggedInCount);
        result.put("notLoginCount", Math.max(0, shouldCount - loggedInCount));
        result.put("submittedCount", submittedCount);
        result.put("notSubmitCount", Math.max(0, shouldCount - submittedCount));
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    // 2. 明细：filter = all / login / nologin / submitted / unsubmitted
    private void doMonitor(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        if (examId == null) {
            writeJson(resp, 400, "examId 不能为空");
            return;
        }

        String filter = trim(req.getParameter("filter"));
        if (filter.isEmpty()) {
            filter = "all";
        }
        if (!"all".equals(filter) && !"login".equals(filter) && !"nologin".equals(filter)
                && !"submitted".equals(filter) && !"unsubmitted".equals(filter)) {
            writeJson(resp, 400, "filter 取值不合法，应为 all/login/nologin/submitted/unsubmitted");
            return;
        }

        Exam exam = examDao.getById(examId);
        if (exam == null) {
            writeJson(resp, 400, "考试不存在");
            return;
        }

        // 两张表各拉一次，在内存里组，学生名单不会到万级，够用
        Map<Integer, LoginBind> bindMap = new HashMap<>();
        for (LoginBind bind : loginBindDao.listByExamId(examId)) {
            bindMap.put(bind.getStudentId(), bind);
        }
        Map<Integer, Submission> subMap = new HashMap<>();
        for (Submission sub : submissionDao.listByExamId(examId)) {
            subMap.put(sub.getStudentId(), sub);
        }

        List<Map<String, Object>> data = new ArrayList<>();
        int shouldCount = 0;
        int loggedInCount = 0;
        int submittedCount = 0;

        for (Student student : studentDao.listByExamId(examId)) {
            shouldCount++;
            LoginBind bind = bindMap.get(student.getId());
            Submission sub = subMap.get(student.getId());
            boolean loggedIn = bind != null;
            boolean submitted = sub != null;
            if (loggedIn) {
                loggedInCount++;
            }
            if (submitted) {
                submittedCount++;
            }

            if (!matchFilter(filter, loggedIn, submitted)) {
                continue;
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studentId", student.getId());
            item.put("studentNo", student.getStudentNo());
            item.put("studentName", student.getName());
            item.put("className", student.getClassName());
            item.put("loggedIn", loggedIn);
            item.put("ipAddress", loggedIn ? bind.getIpAddress() : null);
            item.put("loginTime", loggedIn ? formatTime(bind.getLoginTime()) : null);
            item.put("submitted", submitted);
            item.put("submitTime", submitted ? formatTime(sub.getSubmitTime()) : null);
            data.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("examId", examId);
        result.put("examName", exam.getName());
        result.put("examStatus", exam.getStatus());
        result.put("filter", filter);
        result.put("shouldCount", shouldCount);
        result.put("loggedInCount", loggedInCount);
        result.put("submittedCount", submittedCount);
        result.put("total", data.size());
        result.put("data", data);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    // 3. 解除锁定：只删 login_bind，不动 submission
    private void doUnbind(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        Integer studentId = parseInt(req.getParameter("studentId"));
        if (examId == null || studentId == null) {
            writeJson(resp, 400, "examId 与 studentId 均不能为空");
            return;
        }

        Exam exam = examDao.getById(examId);
        if (exam == null) {
            writeJson(resp, 400, "考试不存在");
            return;
        }
        if (exam.getStatus() == null || exam.getStatus() != 1) {
            writeJson(resp, 400, "考试已结束，不能解除锁定");
            return;
        }

        int rows = loginBindDao.deleteByExamAndStudent(examId, studentId);
        if (rows == 0) {
            writeJson(resp, 400, "该学生本场没有登录记录");
            return;
        }

        log.info("解除 IP 锁定, examId={}, studentId={}, rows={}", examId, studentId, rows);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "已解除锁定，学生可重新登录");
        result.put("rows", rows);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    // 4. 绑定明细：可按 ip 或学号过滤，用于排查「两台机器同一学号」
    private void doBindList(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        if (examId == null) {
            writeJson(resp, 400, "examId 不能为空");
            return;
        }

        List<Map<String, Object>> rows = loginBindDao.listBindDetail(
                examId, trim(req.getParameter("ip")), trim(req.getParameter("studentNo")));

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studentId", row.get("studentId"));
            item.put("studentNo", row.get("studentNo"));
            item.put("studentName", row.get("studentName"));
            item.put("className", row.get("className"));
            item.put("ipAddress", row.get("ipAddress"));
            item.put("loginTime", formatTime(row.get("loginTime")));
            data.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("examId", examId);
        result.put("total", data.size());
        result.put("data", data);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    private boolean matchFilter(String filter, boolean loggedIn, boolean submitted) {
        switch (filter) {
            case "login":
                return loggedIn;
            case "nologin":
                return !loggedIn;
            case "submitted":
                return submitted;
            case "unsubmitted":
                return !submitted;
            default:
                return true;
        }
    }

    private String formatTime(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof java.sql.Timestamp) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.sql.Timestamp) v);
        }
        if (v instanceof java.util.Date) {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) v);
        }
        if (v instanceof java.time.LocalDateTime) {
            return ((java.time.LocalDateTime) v).format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return v.toString();
    }

    private boolean isTeacherOrAdmin(User user) {
        if (user == null || user.getRole() == null) {
            return false;
        }
        int role = user.getRole();
        return role == 1 || role == 2 || (user.getIsAdmin() != null && user.getIsAdmin() == 1);
    }

    private Integer parseInt(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        return Integer.valueOf(s.trim());
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    // 与 LoginServlet 保持一致：HTTP 状态恒为 200，业务码放 body
    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}
