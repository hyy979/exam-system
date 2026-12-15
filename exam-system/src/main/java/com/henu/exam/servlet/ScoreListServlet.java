package com.henu.exam.servlet;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// #54 教师查看本场成绩
public class ScoreListServlet extends HttpServlet {

    private final SubmissionDao submissionDao = new SubmissionDao();
    private final ExamDao examDao = new ExamDao();
    private static final Logger log = LogUtil.getLogger(ScoreListServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (!isTeacherOrAdmin(loginUser)) {
            writeJson(resp, 403, "仅教师或管理员可访问");
            return;
        }

        try {
            String examIdText = req.getParameter("examId");
            if (examIdText == null || examIdText.trim().isEmpty()) {
                writeJson(resp, 400, "examId 不能为空");
                return;
            }
            Integer examId = Integer.valueOf(examIdText.trim());

            Exam exam = examDao.getById(examId);
            if (exam == null) {
                writeJson(resp, 400, "考试不存在");
                return;
            }

            List<Map<String, Object>> rows = submissionDao.listScoresByExam(examId);
            List<Map<String, Object>> data = new ArrayList<>();
            int submittedCount = 0;
            int gradedCount = 0;

            for (Map<String, Object> row : rows) {
                boolean submitted = row.get("submissionId") != null;
                Object scoreObj = row.get("score");
                boolean graded = scoreObj != null;
                if (submitted) {
                    submittedCount++;
                }
                if (graded) {
                    gradedCount++;
                }

                Map<String, Object> item = new LinkedHashMap<>();
                item.put("studentId", row.get("studentId"));
                item.put("studentNo", row.get("studentNo"));
                item.put("studentName", row.get("studentName"));
                item.put("className", row.get("className"));
                item.put("submitted", submitted);
                item.put("submitTime", formatTime(row.get("submitTime")));
                item.put("score", scoreObj == null ? null : scoreObj.toString());
                item.put("graded", graded);
                data.add(item);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("code", 200);
            result.put("msg", "查询成功");
            result.put("examId", examId);
            result.put("examName", exam.getName());
            result.put("examStatus", exam.getStatus());
            result.put("total", rows.size());
            result.put("submittedCount", submittedCount);
            result.put("gradedCount", gradedCount);
            result.put("data", data);
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (NumberFormatException e) {
            writeJson(resp, 400, "examId 格式不正确");
        } catch (Exception e) {
            log.error("查询成绩列表异常", e);
            writeJson(resp, 500, "系统繁忙，请稍后重试");
        }
    }

    private String formatTime(Object v) {
        if (v == null) {
            return null;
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
        if (user == null) {
            return false;
        }
        Integer role = user.getRole();
        Integer isAdmin = user.getIsAdmin();
        return (role != null && (role == 1 || role == 2)) || (isAdmin != null && isAdmin == 1);
    }

    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}
