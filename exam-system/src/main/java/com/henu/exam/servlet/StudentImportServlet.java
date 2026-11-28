package com.henu.exam.servlet;

import com.henu.exam.service.StudentService;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

// 1. 修改路径：加上 /exam
//@WebServlet("/api/exam/student/import")
//@MultipartConfig
public class StudentImportServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        try {
            Integer examId = Integer.parseInt(req.getParameter("examId"));
            Part filePart = req.getPart("file");

            if (filePart == null || filePart.getSize() == 0) {
                result.put("code", 400);
                result.put("msg", "未选择文件");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            try (InputStream in = filePart.getInputStream()) {
                StudentService.ImportResult importResult = studentService.importStudents(examId, in);

                // 2. 使用 JsonUtil 组装返回数据，拒绝手拼
                result.put("code", 200);
                result.put("msg", "导入完成");
                Map<String, Integer> data = new HashMap<>();
                data.put("success", importResult.successCount);
                data.put("duplicate", importResult.duplicateCount);
                data.put("invalid", importResult.invalidCount);
                result.put("data", data);

                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }
        } catch (Exception e) {
            // 3. 规范异常输出：控制台打印详细堆栈，前端只给友好提示
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}