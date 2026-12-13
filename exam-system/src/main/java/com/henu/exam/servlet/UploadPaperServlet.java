package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class UploadPaperServlet extends HttpServlet {
    private ExamDao examDao = new ExamDao();
    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(UploadPaperServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isStaff(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "无权限访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        // 提前提取参数，方便在 catch 块中记录
        String examIdStr = req.getParameter("examId");
        String fileName = "未知文件";

        // 上传大小阈值读配置 upload_max_size（字节，默认 50MB）
        int maxSizeBytes = new SystemConfigDao().getInt("upload_max_size", 52428800);
        long maxMb = maxSizeBytes / 1024 / 1024;

        try {
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId = Integer.parseInt(examIdStr);

            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getStatus() != 0) {
                throw new BusinessException("仅允许在未开始的考试中上传试卷");
            }

            // 记录旧试卷文件名，上传成功后清理
            String oldFileName = exam.getPaperFile();

            Part filePart = req.getPart("file");
            if (filePart == null || filePart.getSize() == 0) {
                throw new BusinessException("未选择文件");
            }

            if (filePart.getSize() > maxSizeBytes) {
                throw new BusinessException("文件大小不能超过" + maxMb + "MB");
            }

            fileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String lowerName = fileName.toLowerCase();
            if (lowerName.endsWith(".exe") || lowerName.endsWith(".sh") || lowerName.endsWith(".bat") || lowerName.endsWith(".jsp") || lowerName.endsWith(".php")) {
                throw new BusinessException("禁止上传可执行脚本类危险文件");
            }

            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");

            File saveDir = new File(basePath + File.separator + "exam_files" + File.separator + examId + File.separator + "paper");
            if (!saveDir.exists()) saveDir.mkdirs();

            File destFile = new File(saveDir, fileName);
            try (InputStream in = filePart.getInputStream()) {
                Files.copy(in, destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            examDao.updatePaperFile(examId, fileName);

            // 2. 记录业务成功日志 (INFO)
            log.info("试卷上传成功, examId={}, fileName={}, size={} bytes", examId, fileName, filePart.getSize());

            // 清理旧试卷文件（文件名不同时删除）
            if (oldFileName != null && !oldFileName.isEmpty() && !oldFileName.equals(fileName)) {
                File oldFile = new File(saveDir, oldFileName);
                if (oldFile.exists() && oldFile.delete()) {
                    log.info("已删除旧试卷文件, examId={}, oldFileName={}", examId, oldFileName);
                }
            }

            result.put("code", 200);
            result.put("msg", "试卷上传成功");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (IllegalStateException e) {
            // 容器层抛出的文件大小超限异常
            log.warn("试卷上传超出容器大小限制, examId={}, fileName={}", examIdStr, fileName);
            result.put("code", 400);
            result.put("msg", "文件大小不能超过" + maxMb + "MB");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (BusinessException e) {
            // 记录业务异常
            log.warn("试卷上传业务受限: {}, examId={}", e.getMessage(), examIdStr);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            // 替换 printStackTrace，记录详细现场
            log.error("试卷上传发生系统异常, examId={}, fileName={}", examIdStr, fileName, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}