package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.SubmissionService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

// 删除 @WebServlet 注释
public class SubmissionDownloadServlet extends HttpServlet {
    private SubmissionService submissionService = new SubmissionService();
    private ExamDao examDao = new ExamDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        try {
            // 1. 统一权限校验
            if (!AuthUtil.isStaff(req.getSession(false))) {
                result.put("code", 403);
                result.put("msg", "无权限访问");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            Integer examId = Integer.parseInt(req.getParameter("examId"));
            String type = req.getParameter("type");

            // 2. 校验考试状态（必须已结束）
            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getStatus() != 2) {
                throw new BusinessException("考试未结束，暂不可导出答卷");
            }

            File tempDir = (File) getServletContext().getAttribute("jakarta.servlet.context.tempdir");
            if (tempDir == null) tempDir = new File(System.getProperty("java.io.tmpdir"));

            // 3. 从 db.properties 读路径
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String baseUploadPath = prop.getProperty("upload.base_path");
            if (baseUploadPath == null || baseUploadPath.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "上传目录未配置");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            if ("zip".equals(type)) {
                File zipFile = submissionService.packAllSubmissions(examId, tempDir, baseUploadPath);
                if (zipFile == null || !zipFile.exists()) {
                    result.put("code", 404);
                    result.put("msg", "暂无学生提交文件");
                    resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                    return;
                }

                resp.setContentType("application/zip");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_all.zip\"");

                // 4. 成功发给浏览器后，再标记已下载，并清理临时 ZIP
                try {
                    sendFileToBrowser(zipFile, resp.getOutputStream());
                    examDao.updatePaperDownloaded(examId);
                } finally {
                    if (zipFile.exists()) zipFile.delete(); // 删掉临时文件
                }

            } else if ("excel".equals(type)) {
                resp.setContentType("application/vnd.ms-excel");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_info.xls\"");
                submissionService.exportSubmissionInfo(examId, resp.getOutputStream());
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }

        } catch (BusinessException e) {
            // 业务异常返回 400 + 原话
            result.put("code", 400);
            result.put("msg", e.getMessage());
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }

    private void sendFileToBrowser(File file, OutputStream out) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = fis.read(buffer)) != -1) out.write(buffer, 0, len);
            out.flush();
        }
    }
}