package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.User;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

// 新增考试接口
public class ExamAddServlet extends HttpServlet {
    // 1. 引入统一的 Logger
    private static final Logger log = LogUtil.getLogger(ExamAddServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        String name = request.getParameter("name");
        User loginUser = (User) request.getSession().getAttribute("loginUser");
        String operator = (loginUser != null) ? loginUser.getUsername() : "未知用户";

        try {
            String startTimeStr = request.getParameter("startTime");
            String autoStartStr = request.getParameter("autoStart");
            String durationStr = request.getParameter("duration");
            String description = request.getParameter("description");

            // 参数校验
            if (name == null || name.trim().isEmpty() || startTimeStr == null || startTimeStr.trim().isEmpty()) {
                response.setStatus(400);
                result.put("code", 400);
                result.put("msg", "考试名称和开始时间不能为空");
            } else {
                // 未登录校验
                if (loginUser == null) {
                    response.setStatus(401);
                    result.put("code", 401);
                    result.put("msg", "未登录");
                } else {
                    Exam exam = new Exam();
                    exam.setName(name.trim());
                    exam.setStartTime(LocalDateTime.parse(startTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                    exam.setAutoStart("1".equals(autoStartStr) ? 1 : 0);
                    exam.setDuration(durationStr != null && !durationStr.isEmpty() ? Integer.parseInt(durationStr) : null);
                    exam.setDescription(description);
                    exam.setCreatorId(loginUser.getId());

                    ExamDao examDao = new ExamDao();
                    int id = examDao.insert(exam);

                    // 2. 记录业务成功日志 (INFO)
                    log.info("新增考试成功, examId={}, name={}, creatorId={}", id, name, loginUser.getId());

                    result.put("code", 200);
                    result.put("msg", "创建成功");
                    result.put("data", id);
                }
            }
        } catch (Exception e) {
            // 3. 替换 printStackTrace 并脱敏 500 报错
            log.error("新增考试发生系统异常, name={}, operator={}", name, operator, e);
            response.setStatus(500);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}