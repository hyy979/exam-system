package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.SubmissionService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class SubmissionDownloadServlet extends HttpServlet {
    private SubmissionService submissionService = new SubmissionService();
    private ExamDao examDao = new ExamDao();
    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(SubmissionDownloadServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        // 提前提取参数，方便在 catch 块中打日志
        String examIdStr = req.getParameter("examId");
        String type = req.getParameter("type");

        try {
            // 统一权限校验
            if (!AuthUtil.isStaff(req.getSession(false))) {
                result.put("code", 403);
                result.put("msg", "无权限访问");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId = Integer.parseInt(examIdStr);

            // 校验考试状态（必须已结束）
            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getStatus() != 2) {
                throw new BusinessException("考试未结束，暂不可导出答卷");
            }

            File tempDir = (File) getServletContext().getAttribute("jakarta.servlet.context.tempdir");
            if (tempDir == null) tempDir = new File(System.getProperty("java.io.tmpdir"));

            // 从 db.properties 读路径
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

                // ================= 组长要求的改动 5 开始 =================
                int fileCount;
                try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zipFile)) {
                    fileCount = zf.size();
                } catch (IOException ignored) {
                    fileCount = -1;
                }
                // ================= 组长要求的改动 5 结束 =================

                resp.setContentType("application/zip");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_all.zip\"");

                // 成功发给浏览器后，再标记已下载，并清理临时 ZIP
                try {
                    sendFileToBrowser(zipFile, resp.getOutputStream());
                    examDao.updatePaperDownloaded(examId);

                    // 2. 记录下载成功日志 (INFO)，带上文件数 fileCount
                    log.info("下载答卷 ZIP 成功, examId={}, 文件数={}", examId, fileCount);
                } finally {
                    if (zipFile.exists()) zipFile.delete(); // 删掉临时文件
                }

            } else if ("excel".equals(type)) {
                resp.setContentType("application/vnd.ms-excel");
                resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_info.xls\"");
                submissionService.exportSubmissionInfo(examId, resp.getOutputStream());
                // 3. 记录导出成功日志 (INFO)
                log.info("导出提交信息 Excel 成功, examId={}", examId);
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }

        } catch (BusinessException e) {
            // 记录业务受限日志 (WARN)
            log.warn("下载/导出答卷业务受限: {}, examId={}, type={}", e.getMessage(), examIdStr, type);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            // 4. 替换 printStackTrace，并带参记录错误 (ERROR)
            log.error("下载/导出答卷发生系统异常, examId={}, type={}", examIdStr, type, e);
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