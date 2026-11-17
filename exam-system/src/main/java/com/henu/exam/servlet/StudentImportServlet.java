package com.henu.exam.servlet;

import com.henu.exam.service.StudentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;

@WebServlet("/api/student/import")
@MultipartConfig // 告诉 Tomcat，这个接口接收文件上传
public class StudentImportServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        // 设置响应格式为 JSON，并支持中文
        resp.setContentType("application/json;charset=UTF-8");

        try {
            // 1. 获取前端传来的考试ID
            Integer examId = Integer.parseInt(req.getParameter("examId"));

            // 2. 获取前端上传的 Excel 文件
            Part filePart = req.getPart("file");
            if (filePart == null || filePart.getSize() == 0) {
                resp.getWriter().write("{\"code\":400, \"msg\":\"未选择文件\"}");
                return;
            }

            // 3. 将文件流交给你的 Service 层处理（底层调用你的 ExcelUtil）
            try (InputStream in = filePart.getInputStream()) {
                StudentService.ImportResult result = studentService.importStudents(examId, in);

                // 4. 返回导入结果 JSON 给前端
                String json = String.format(
                        "{\"code\":200, \"msg\":\"导入完成\", \"data\":{\"success\":%d, \"duplicate\":%d, \"invalid\":%d}}",
                        result.successCount, result.duplicateCount, result.invalidCount
                );
                resp.getWriter().write(json);
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.getWriter().write("{\"code\":500, \"msg\":\"导入失败：" + e.getMessage() + "\"}");
        }
    }
}