package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.IpUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class SubmitAnswerServlet extends HttpServlet {
    private ExamDao examDao = new ExamDao();
    private StudentDao studentDao = new StudentDao();
    private SubmissionDao submissionDao = new SubmissionDao();
    private SystemConfigDao systemConfigDao = new SystemConfigDao();
    private static final Logger log = LogUtil.getLogger(SubmitAnswerServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        HttpSession session = req.getSession(false);
        User loginUser = (session != null) ? (User) session.getAttribute("loginUser") : null;

        // 上传大小阈值读配置 upload_max_size（字节，默认 50MB）
        int maxSizeBytes = systemConfigDao.getInt("upload_max_size", 52428800);
        long maxMb = maxSizeBytes / 1024 / 1024;

        try {
            if (loginUser == null) {
                throw new BusinessException("未登录");
            }

            String examIdStr = req.getParameter("examId");
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }

            // 兜底考试ID格式错误
            Integer examId;
            try {
                examId = Integer.parseInt(examIdStr);
            } catch (NumberFormatException e) {
                throw new BusinessException("考试ID格式错误");
            }

            // 1. 校验考试状态 (必须进行中 status=1)
            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getStatus() != 1) {
                throw new BusinessException("考试未开始或已结束，无法提交答案");
            }

            // 2. 获取学生真实信息
            String studentNo = loginUser.getUsername(); // 学号
            Student student = studentDao.findByExamIdAndNo(examId, studentNo);
            if (student == null) {
                throw new BusinessException("您不在本场考试的名单中");
            }

            // 3. 获取上传文件
            Part filePart = req.getPart("file");
            if (filePart == null || filePart.getSize() == 0) {
                throw new BusinessException("请选择要上传的文件");
            }

            // 大小校验（阈值读配置）
            if (filePart.getSize() > maxSizeBytes) {
                throw new BusinessException("文件大小不能超过" + maxMb + "MB");
            }

            // 4. 文件类型白名单校验
            String fileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String lowerName = fileName.toLowerCase();
            boolean isAllowed = lowerName.endsWith(".pdf") || lowerName.endsWith(".doc") || lowerName.endsWith(".docx")
                    || lowerName.endsWith(".zip") || lowerName.endsWith(".rar") || lowerName.endsWith(".txt");
            if (!isAllowed) {
                throw new BusinessException("仅支持上传 pdf/doc/docx/zip/rar/txt 格式的文件");
            }

            // 5. 准备存储路径 {examId}/{学号} (组长要求：去掉了 exam_files)
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");
            // 核心修改点：去掉了 "exam_files"
            File studentDir = new File(basePath + File.separator + examId + File.separator + studentNo);

            if (!studentDir.exists()) {
                studentDir.mkdirs();
            }

            // 6. 先写临时文件，成功后再替换
            File tempFile = new File(studentDir, fileName + ".tmp");
            try (InputStream in = filePart.getInputStream()) {
                Files.copy(in, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            // 临时文件写成功了，再清理旧文件
            File[] oldFiles = studentDir.listFiles();
            if (oldFiles != null) {
                for (File f : oldFiles) {
                    // 跳过刚存的临时文件
                    if (!f.getName().equals(fileName + ".tmp")) {
                        f.delete();
                    }
                }
            }

            // 将临时文件重命名为正式文件
            File destFile = new File(studentDir, fileName);
            tempFile.renameTo(destFile);

            // 7. 记录到数据库
            // 使用 IpUtil 获取真实 IP
            String clientIp = IpUtil.getClientIp(req);
            Submission submission = new Submission();
            submission.setExamId(examId);
            submission.setStudentId(student.getId());
            submission.setFileName(fileName);
            submission.setFileSize(filePart.getSize());
            submission.setIpAddress(clientIp);

            submissionDao.insertOrUpdate(submission);

            // 8. 返回给前端的数据
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            Map<String, Object> data = new HashMap<>();
            data.put("fileName", fileName);
            data.put("fileSize", filePart.getSize());
            data.put("submitTime", sdf.format(new Date()));

            log.info("学生提交答卷成功, examId={}, studentNo={}, fileName={}", examId, studentNo, fileName);

            result.put("code", 200);
            result.put("msg", "提交成功");
            result.put("data", data);
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (BusinessException e) {
            log.warn("学生提交答卷受限: {}", e.getMessage());
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (IllegalStateException e) {
            // 容器层抛出的文件大小超限异常，提示文案跟配置阈值走
            log.warn("文件上传超出大小限制");
            result.put("code", 400);
            result.put("msg", "文件大小不能超过 " + maxMb + "MB");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            log.error("学生提交答卷发生系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}