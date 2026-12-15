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
    private static final Logger log = LogUtil.getLogger(SubmissionDownloadServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        String examIdStr = req.getParameter("examId");

        try {
            // 1. 统一权限校验 (仅教师/管理员)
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

            // 2. 校验考试状态（必须已结束 status=2）
            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getStatus() != 2) {
                throw new BusinessException("考试未结束，暂不可下载答卷");
            }

            File tempDir = (File) getServletContext().getAttribute("jakarta.servlet.context.tempdir");
            if (tempDir == null) tempDir = new File(System.getProperty("java.io.tmpdir"));

            // 读路径配置：与上传端保持一致，缺省 ./upload
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                if (is != null) prop.load(is);
            }
            String baseUploadPath = prop.getProperty("upload.base_path", "./upload");
            if (baseUploadPath == null || baseUploadPath.trim().isEmpty()) {
                baseUploadPath = "./upload";
            }
            File baseDir = new File(baseUploadPath.trim());
            if (!baseDir.isAbsolute()) {
                baseDir = new File(System.getProperty("user.dir"), baseUploadPath.trim());
            }
            baseUploadPath = baseDir.getCanonicalPath();
            log.info("下载答卷使用上传根目录: {}", baseUploadPath);

            // 3. 执行打包
            File zipFile = submissionService.packAllSubmissions(examId, tempDir, baseUploadPath);
            if (zipFile == null || !zipFile.exists()) {
                result.put("code", 404);
                result.put("msg", "本场暂无答卷文件（无提交记录或服务器端答卷文件缺失）");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            // 统计文件数（包含那个 Excel）
            int fileCount;
            try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zipFile)) {
                fileCount = zf.size();
            } catch (IOException ignored) {
                fileCount = -1;
            }

            resp.setContentType("application/zip");
            resp.setHeader("Content-Disposition", "attachment; filename=\"exam_" + examId + "_all.zip\"");

            // 4. 发送并清理
            try {
                sendFileToBrowser(zipFile, resp.getOutputStream());
                try {
                    examDao.updatePaperDownloaded(examId);
                } catch (Exception e) {
                    log.error("答卷已下发但下载标记写入失败, examId={}", examId, e);
                }
                log.info("下载答卷 ZIP 成功, examId={}, 文件数={}", examId, fileCount);
            } finally {
                if (zipFile.exists()) zipFile.delete();
            }

        } catch (BusinessException e) {
            log.warn("下载答卷业务受限: {}, examId={}", e.getMessage(), examIdStr);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            log.error("下载答卷发生系统异常, examId={}", examIdStr, e);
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