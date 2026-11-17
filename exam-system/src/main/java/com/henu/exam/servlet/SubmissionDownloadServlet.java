package com.henu.exam.servlet;

import com.henu.exam.service.SubmissionService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

@WebServlet("/api/submission/download")
public class SubmissionDownloadServlet extends HttpServlet {
    private SubmissionService submissionService = new SubmissionService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Integer examId = Integer.parseInt(req.getParameter("examId"));
            String type = req.getParameter("type"); // 前端传 type=zip 或 type=excel

            // 1. 动态获取当前服务器（Tomcat）的临时目录
            File tempDir = (File) getServletContext().getAttribute("jakarta.servlet.context.tempdir");
            if (tempDir == null) {
                tempDir = new File(System.getProperty("java.io.tmpdir"));
            }

            // 2. 动态获取原始上传文件的目录：直接取当前 Web 应用下的 /upload 目录
            // 这样无论谁电脑上运行项目，它都会自动适配
            String baseUploadPath = getServletContext().getRealPath("/upload");

            // 如果目录不存在，通常说明还没有文件上传过，或可以提前创建一下
            File uploadDir = new File(baseUploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }

            if ("zip".equals(type)) {
                File zipFile = submissionService.packAllSubmissions(examId, tempDir, baseUploadPath);
                if (zipFile == null || !zipFile.exists()) {
                    resp.setContentType("application/json;charset=UTF-8");
                    resp.getWriter().write("{\"code\":404, \"msg\":\"暂无学生提交文件\"}");
                    return;
                }
                resp.setContentType("application/zip");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_all.zip\"");
                sendFileToBrowser(zipFile, resp.getOutputStream());

            } else if ("excel".equals(type)) {
                resp.setContentType("application/vnd.ms-excel");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_info.xls\"");
                submissionService.exportSubmissionInfo(examId, resp.getOutputStream());

            } else {
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"code\":400, \"msg\":\"参数错误，请指定 type=zip 或 type=excel\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();
            if (!resp.isCommitted()) {
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"code\":500, \"msg\":\"下载失败：" + e.getMessage() + "\"}");
            }
        }
    }

    private void sendFileToBrowser(File file, OutputStream out) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = fis.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
        }
    }
}