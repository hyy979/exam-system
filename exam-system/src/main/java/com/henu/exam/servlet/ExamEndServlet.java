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
import java.util.HashMap;
import java.util.Map;

 // 结束考试接口
public class ExamEndServlet extends HttpServlet {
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
                } else if (exam.getStatus() != 1) {
                    result.put("code", 400);
                    result.put("msg", "仅进行中的考试可结束");
                } else {
                    int rows = examDao.endExam(exam.getId());
                    if (rows > 0) {
                        result.put("code", 200);
                        result.put("msg", "考试已结束");
                    } else {
                        result.put("code", 500);
                        result.put("msg", "结束失败");
                    }
                }
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "结束失败：" + e.getMessage());
            e.printStackTrace();
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}