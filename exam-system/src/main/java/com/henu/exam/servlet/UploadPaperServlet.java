package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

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

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        // 1. 权限校验
        if (!AuthUtil.isStaff(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "无权限访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            String examIdStr = req.getParameter("examId");
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId = Integer.parseInt(examIdStr);

            // 2. 校验考试状态：仅允许 status=0 的考试上传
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

            // 3. 大小限制 50MB（兜底判断，超限主要靠容器异常捕获）
            if (filePart.getSize() > 50L * 1024 * 1024) {
                throw new BusinessException("文件大小不能超过50MB");
            }

            // 4. 获取文件名与防脚本校验
            String fileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String lowerName = fileName.toLowerCase();
            if (lowerName.endsWith(".exe") || lowerName.endsWith(".sh") || lowerName.endsWith(".bat") || lowerName.endsWith(".jsp") || lowerName.endsWith(".php")) {
                throw new BusinessException("禁止上传可执行脚本类危险文件");
            }

            // 5. 读取路径配置
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");

            // 6. 构造目录 /exam_files/{examId}/paper/
            File saveDir = new File(basePath + File.separator + "exam_files" + File.separator + examId + File.separator + "paper");
            if (!saveDir.exists()) saveDir.mkdirs();

            // 7. 保存文件 (多次上传覆盖)
            File destFile = new File(saveDir, fileName);
            try (InputStream in = filePart.getInputStream()) {
                Files.copy(in, destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            // 8. 更新数据库
            examDao.updatePaperFile(examId, fileName);

            // 9. 清理旧试卷文件（文件名不同时删除）
            if (oldFileName != null && !oldFileName.isEmpty() && !oldFileName.equals(fileName)) {
                File oldFile = new File(saveDir, oldFileName);
                if (oldFile.exists()) {
                    oldFile.delete();
                }
            }

            result.put("code", 200);
            result.put("msg", "试卷上传成功");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (IllegalStateException e) {
            // 容器层面抛出的文件大小超限异常
            result.put("code", 400);
            result.put("msg", "文件大小不能超过50MB");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}