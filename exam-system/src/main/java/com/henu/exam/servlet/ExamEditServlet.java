package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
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

// 编辑考试接口
public class ExamEditServlet extends HttpServlet {
    // 1. 引入 Logger
    private static final Logger log = LogUtil.getLogger(ExamEditServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        String idStr = request.getParameter("id");
        String name = request.getParameter("name");

        // 获取当前操作人
        User loginUser = (User) request.getSession().getAttribute("loginUser");
        String operator = (loginUser != null) ? loginUser.getUsername() : "未知用户";

        try {
            String startTimeStr = request.getParameter("startTime");
            String autoStartStr = request.getParameter("autoStart");
            String durationStr = request.getParameter("duration");
            String description = request.getParameter("description");

            if (idStr == null || idStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "考试ID不能为空");
            } else {
                Exam exam = new Exam();
                exam.setId(Integer.parseInt(idStr));
                exam.setName(name.trim());
                exam.setStartTime(LocalDateTime.parse(startTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                exam.setAutoStart("1".equals(autoStartStr) ? 1 : 0);
                exam.setDuration(durationStr != null && !durationStr.isEmpty() ? Integer.parseInt(durationStr) : null);
                exam.setDescription(description);

                ExamDao examDao = new ExamDao();
                int rows = examDao.updateBasicInfo(exam);
                if (rows > 0) {
                    // 2. 记录业务成功日志 (INFO)
                    log.info("编辑考试成功, examId={}, name={}, operator={}", idStr, name, operator);
                    result.put("code", 200);
                    result.put("msg", "修改成功");
                } else {
                    result.put("code", 400);
                    result.put("msg", "修改失败，考试已开始或不存在");
                }
            }
        } catch (Exception e) {
            // 3. 替换 printStackTrace 并脱敏报错
            log.error("编辑考试发生系统异常, examId={}, operator={}", idStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}