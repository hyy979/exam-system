package com.henu.exam.servlet;

import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.StudentService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class StudentImportServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        // 1. 统一权限校验
        if (!AuthUtil.isStaff(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "无权限访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            String examIdStr = req.getParameter("examId");
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "参数错误：缺少考试ID");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }
            Integer examId = Integer.parseInt(examIdStr);
            Part filePart = req.getPart("file");

            if (filePart == null || filePart.getSize() == 0) {
                result.put("code", 400);
                result.put("msg", "未选择文件");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            try (InputStream in = filePart.getInputStream()) {
                StudentService.ImportResult importResult = studentService.importStudents(examId, in);

                result.put("code", 200);
                result.put("msg", "导入完成");
                Map<String, Integer> data = new HashMap<>();
                data.put("success", importResult.successCount);
                data.put("duplicate", importResult.duplicateCount);
                data.put("invalid", importResult.invalidCount);
                result.put("data", data);

                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }
        } catch (BusinessException e) {
            // 2. 业务异常单独捕获（如：考试已开始，禁止导入），返回 400 和具体原因
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            // 3. 系统异常，返回 500 并隐藏堆栈
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}