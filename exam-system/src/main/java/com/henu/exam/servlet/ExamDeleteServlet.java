package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.henu.exam.util.JsonUtil;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

 // 删除考试接口
public class ExamDeleteServlet extends HttpServlet {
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
                int rows = examDao.deleteById(Integer.parseInt(idStr));
                if (rows > 0) {
                    result.put("code", 200);
                    result.put("msg", "删除成功");
                } else {
                    result.put("code", 400);
                    result.put("msg", "删除失败，考试已开始或不存在");
                }
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "删除失败：" + e.getMessage());
            e.printStackTrace();
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}