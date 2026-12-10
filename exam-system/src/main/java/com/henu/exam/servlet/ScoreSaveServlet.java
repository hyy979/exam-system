package com.henu.exam.servlet;

import com.fasterxml.jackson.databind.JsonNode;
import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// #54 成绩录入：单条 saveScore / 批量 saveScores
public class ScoreSaveServlet extends HttpServlet {

    private final SubmissionDao submissionDao = new SubmissionDao();
    private final ExamDao examDao = new ExamDao();
    private static final Logger log = LogUtil.getLogger(ScoreSaveServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (!isTeacherOrAdmin(loginUser)) {
            writeJson(resp, 403, "无权限操作");
            return;
        }

        try {
            // 两个地址映射到同一个 Servlet，用路径区分单条还是批量
            if ("/api/exam/saveScores".equals(req.getServletPath())) {
                doBatch(req, resp);
            } else {
                doSingle(req, resp);
            }
        } catch (NumberFormatException e) {
            writeJson(resp, 400, "参数格式不正确");
        } catch (Exception e) {
            log.error("录入成绩异常", e);
            writeJson(resp, 500, "系统繁忙，请稍后重试");
        }
    }

    // 单条录入
    private void doSingle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        Integer studentId = parseInt(req.getParameter("studentId"));
        String scoreText = trim(req.getParameter("score"));

        if (examId == null || studentId == null || scoreText.isEmpty()) {
            writeJson(resp, 400, "examId、studentId、score 均不能为空");
            return;
        }

        String examMsg = checkExamWritable(examId);
        if (examMsg != null) {
            writeJson(resp, 400, examMsg);
            return;
        }

        BigDecimal score = parseScore(scoreText);
        if (score == null) {
            writeJson(resp, 400, "成绩格式不正确，应为 0~100 且最多一位小数");
            return;
        }

        int rows = submissionDao.updateScore(examId, studentId, score);
        if (rows == 0) {
            writeJson(resp, 400, "该学生本场没有提交记录，无法录入成绩");
            return;
        }

        log.info("成绩录入成功, examId={}, studentId={}, score={}", examId, studentId, score);
        writeJson(resp, 200, "成绩录入成功");
    }

    // 批量录入：scores 为 JSON 数组，形如 [{"studentId":1,"score":88.5},{"studentId":2,"score":91}]
    private void doBatch(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        Integer examId = parseInt(req.getParameter("examId"));
        String scoresJson = trim(req.getParameter("scores"));

        if (examId == null || scoresJson.isEmpty()) {
            writeJson(resp, 400, "examId 与 scores 均不能为空");
            return;
        }

        String examMsg = checkExamWritable(examId);
        if (examMsg != null) {
            writeJson(resp, 400, examMsg);
            return;
        }

        JsonNode arr = JsonUtil.getMapper().readTree(scoresJson);
        if (arr == null || !arr.isArray()) {
            writeJson(resp, 400, "scores 必须是 JSON 数组");
            return;
        }

        int success = 0;
        List<Map<String, Object>> failed = new ArrayList<>();

        for (JsonNode node : arr) {
            Integer studentId = node.hasNonNull("studentId") ? node.get("studentId").asInt() : null;
            String scoreText = node.path("score").asText("");

            if (studentId == null) {
                failed.add(failItem(null, "studentId 缺失"));
                continue;
            }
            BigDecimal score = parseScore(scoreText);
            if (score == null) {
                failed.add(failItem(studentId, "成绩格式不正确"));
                continue;
            }
            int rows = submissionDao.updateScore(examId, studentId, score);
            if (rows == 0) {
                failed.add(failItem(studentId, "该学生本场没有提交记录"));
            } else {
                success++;
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", arr.size());
        data.put("success", success);
        data.put("failed", failed);

        log.info("批量成绩录入, examId={}, total={}, success={}, failed={}", examId, arr.size(), success, failed.size());

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("msg", "批量录入完成，成功 " + success + " 条，失败 " + failed.size() + " 条");
        result.put("data", data);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    private Map<String, Object> failItem(Integer studentId, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("studentId", studentId);
        m.put("reason", reason);
        return m;
    }

    // 仅 status=2（已结束）或 3（已清理）可录入成绩
    private String checkExamWritable(Integer examId) throws Exception {
        Exam exam = examDao.getById(examId);
        if (exam == null) {
            return "考试不存在";
        }
        int status = exam.getStatus();
        if (status != 2 && status != 3) {
            return "仅已结束的考试可以录入成绩";
        }
        return null;
    }

    // 0~100，最多一位小数；非法返回 null
    private BigDecimal parseScore(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            BigDecimal score = new BigDecimal(text.trim());
            if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(new BigDecimal("100")) > 0) {
                return null;
            }
            if (score.stripTrailingZeros().scale() > 1) {
                return null;
            }
            return score;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isTeacherOrAdmin(User user) {
        if (user == null) {
            return false;
        }
        Integer role = user.getRole();
        Integer isAdmin = user.getIsAdmin();
        return (role != null && (role == 1 || role == 2)) || (isAdmin != null && isAdmin == 1);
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
