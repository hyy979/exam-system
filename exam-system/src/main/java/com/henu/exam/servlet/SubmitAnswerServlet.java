package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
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
    private static final Logger log = LogUtil.getLogger(SubmitAnswerServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        HttpSession session = req.getSession(false);
        User loginUser = (session != null) ? (User) session.getAttribute("loginUser") : null;

        try {
            if (loginUser == null) {
                throw new BusinessException("未登录");
            }

            String examIdStr = req.getParameter("examId");
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId = Integer.parseInt(examIdStr);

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

            // 4. 文件类型白名单校验
            String fileName = Paths.get(filePart.getSubmittedFileName()).getFileName().toString();
            String lowerName = fileName.toLowerCase();
            boolean isAllowed = lowerName.endsWith(".pdf") || lowerName.endsWith(".doc") || lowerName.endsWith(".docx")
                    || lowerName.endsWith(".zip") || lowerName.endsWith(".rar") || lowerName.endsWith(".txt");
            if (!isAllowed) {
                throw new BusinessException("仅支持上传 pdf/doc/docx/zip/rar/txt 格式的文件");
            }

            // 5. 准备存储路径 {examId}/{学号}
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");
            // 注意：这里如果你们有专门存学生答案的根目录，请自行调整
            File studentDir = new File(basePath + File.separator + "exam_files" + File.separator + examId + File.separator + studentNo);

            // 6. 清空旧文件（保证只有最后一份）
            if (studentDir.exists()) {
                File[] oldFiles = studentDir.listFiles();
                if (oldFiles != null) {
                    for (File f : oldFiles) {
                        f.delete();
                    }
                }
            } else {
                studentDir.mkdirs();
            }

            // 7. 保存新文件（多次同名覆盖）
            File destFile = new File(studentDir, fileName);
            try (InputStream in = filePart.getInputStream()) {
                Files.copy(in, destFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }

            // 8. 记录到数据库
            String clientIp = req.getRemoteAddr(); // 如果有 IPUtil 可替换为 IPUtil.getClientIp(req)
            Submission submission = new Submission();
            submission.setExamId(examId);
            submission.setStudentId(student.getId());
            submission.setFileName(fileName);
            submission.setFileSize(filePart.getSize());
            submission.setIpAddress(clientIp);

            // 这里的 insertOrUpdate 就是你之前写好的，按唯一键更新
            submissionDao.insertOrUpdate(submission);

            // 9. 返回给前端的数据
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
        } catch (Exception e) {
            log.error("学生提交答卷发生系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}