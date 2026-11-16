package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.henu.exam.util.JsonUtil;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

 // 编辑考试接口
public class ExamEditServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        try {
            String idStr = request.getParameter("id");
            String name = request.getParameter("name");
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
                    result.put("code", 200);
                    result.put("msg", "修改成功");
                } else {
                    result.put("code", 400);
                    result.put("msg", "修改失败，考试已开始或不存在");
                }
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "修改失败：" + e.getMessage());
            e.printStackTrace();
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}