package com.henu.exam.servlet;

import com.henu.exam.dao.SubmissionDao;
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

// #54 学生查看本人所有考试成绩
public class StudentScoreServlet extends HttpServlet {

    private final SubmissionDao submissionDao = new SubmissionDao();
    private static final Logger log = LogUtil.getLogger(StudentScoreServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        User loginUser = session == null ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null || loginUser.getRole() == null || loginUser.getRole() != 3) {
            writeJson(resp, 403, "仅学生可查看本人成绩");
            return;
        }

        // 学号从 session 取，不接受前端传参，防止越权查别人
        String stuNo = (String) session.getAttribute("stuNo");
        if (stuNo == null || stuNo.trim().isEmpty()) {
            writeJson(resp, 401, "登录已过期，请重新登录");
            return;
        }

        try {
            List<Map<String, Object>> rows = submissionDao.listScoresByStudentNo(stuNo);
            List<Map<String, Object>> data = new ArrayList<>();

            for (Map<String, Object> row : rows) {
                Object scoreObj = row.get("score");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("examId", row.get("examId"));
                item.put("examName", row.get("examName"));
                item.put("examStatus", row.get("examStatus"));
                item.put("startTime", formatTime(row.get("startTime")));
                item.put("actualEndTime", formatTime(row.get("actualEndTime")));
                item.put("submitTime", formatTime(row.get("submitTime")));
                item.put("fileName", row.get("fileName"));
                item.put("score", scoreObj == null ? null : scoreObj.toString());
                // 未批改时 score 为 null，用 graded 字段明确标注，前端直接显示“未批改”
                item.put("graded", scoreObj != null);
                data.add(item);
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("code", 200);
            result.put("msg", "查询成功");
            result.put("studentNo", stuNo);
            result.put("total", data.size());
            result.put("data", data);
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (Exception e) {
            log.error("学生查询本人成绩异常, studentNo={}", stuNo, e);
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

    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}
