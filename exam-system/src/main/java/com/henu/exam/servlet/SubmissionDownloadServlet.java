package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.User;
import com.henu.exam.service.SubmissionService;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

//@WebServlet("/api/exam/submission/download")
public class SubmissionDownloadServlet extends HttpServlet {
    private SubmissionService submissionService = new SubmissionService();
    private ExamDao examDao = new ExamDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 权限校验：防止学生越权
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("loginUser") == null) {
                result.put("code", 401);
                result.put("msg", "未登录");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            User loginUser = (User) session.getAttribute("loginUser");
            // 假设 role 为 1是教师，2是管理员，0是学生
            if (loginUser.getRole() != null && loginUser.getRole() == 0) {
                result.put("code", 403);
                result.put("msg", "无权限下载");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            Integer examId = Integer.parseInt(req.getParameter("examId"));
            String type = req.getParameter("type");

            // 2. 动态获取临时目录
            File tempDir = (File) getServletContext().getAttribute("jakarta.servlet.context.tempdir");
            if (tempDir == null) {
                tempDir = new File(System.getProperty("java.io.tmpdir"));
            }

            // 3. 统一路径：解决 P0-5 问题
            String baseUploadPath;
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                baseUploadPath = "D:/data/ExamData/testdata/exam_upload"; // 本地测试
            } else {
                baseUploadPath = "/opt/exam_data/upload"; // 云服务器
            }

            if ("zip".equals(type)) {
                File zipFile = submissionService.packAllSubmissions(examId, tempDir, baseUploadPath);
                if (zipFile == null || !zipFile.exists()) {
                    result.put("code", 404);
                    result.put("msg", "暂无学生提交文件");
                    resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                    return;
                }

                // 4. P0-4 解决：打包成功后设置 paper_downloaded=1
                examDao.updatePaperDownloaded(examId);

                resp.setContentType("application/zip");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_all.zip\"");
                sendFileToBrowser(zipFile, resp.getOutputStream());

            } else if ("excel".equals(type)) {
                resp.setContentType("application/vnd.ms-excel");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_info.xls\"");
                submissionService.exportSubmissionInfo(examId, resp.getOutputStream());
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }

        } catch (Exception e) {
            e.printStackTrace();
            if (!resp.isCommitted()) {
                result.put("code", 500);
                result.put("msg", "系统繁忙，请稍后重试");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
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