package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

 // 开启考试接口
public class ExamStartServlet extends HttpServlet {
    private static final int TIME_DEVIATION_MINUTES = 15; // 允许时间偏差15分钟

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        try {
            String idStr = request.getParameter("id");
            if (idStr == null || idStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "考试ID不能为空");
            } else {
                ExamDao examDao = new ExamDao();
                Exam exam = examDao.getById(Integer.parseInt(idStr));

                if (exam == null) {
                    result.put("code", 400);
                    result.put("msg", "考试不存在");
                } else if (exam.getStatus() != 0) {
                    result.put("code", 400);
                    result.put("msg", "仅未开始的考试可开启");
                } else {
                    // 1. 校验当前是否有进行中的考试
                    Exam running = examDao.getCurrentRunning();
                    if (running != null) {
                        result.put("code", 400);
                        result.put("msg", "当前已有考试进行中，同一时间只允许开启一场");
                    } else {
                        // 2. 校验时间偏差
                        long minutes = Duration.between(LocalDateTime.now(), exam.getStartTime()).toMinutes();
                        if (Math.abs(minutes) > TIME_DEVIATION_MINUTES) {
                            result.put("code", 400);
                            result.put("msg", "不在允许开启时间范围内（偏差±" + TIME_DEVIATION_MINUTES + "分钟）");
                        } else {
                            // 3. 开启考试
                            int rows = examDao.startExam(exam.getId());
                            if (rows > 0) {
                                result.put("code", 200);
                                result.put("msg", "考试已开启");
                            } else {
                                result.put("code", 500);
                                result.put("msg", "开启失败");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "开启失败：" + e.getMessage());
            e.printStackTrace();
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}