package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.dao.NoticeDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

// 【#40】考试清理：删除指定考试的答卷、登录绑定、名单记录与相关文件，状态置为已清理
public class CleanExamServlet extends HttpServlet {
    private ExamDao examDao = new ExamDao();
    private SubmissionDao submissionDao = new SubmissionDao();
    private LoginBindDao loginBindDao = new LoginBindDao();
    private StudentDao studentDao = new StudentDao();
    private NoticeDao noticeDao = new NoticeDao();
    private SystemConfigDao systemConfigDao = new SystemConfigDao();
    private static final Logger log = LogUtil.getLogger(CleanExamServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        HttpSession session = req.getSession(false);
        User loginUser = (session != null) ? (User) session.getAttribute("loginUser") : null;
        String operator = (loginUser != null) ? loginUser.getUsername() : "未知用户";
        String examIdStr = req.getParameter("examId");

        try {
            // 1. 权限：仅教师/管理员
            if (!AuthUtil.isStaff(session)) {
                result.put("code", 403);
                result.put("msg", "仅教师或管理员可访问");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            // 2. 参数校验
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId;
            try {
                examId = Integer.parseInt(examIdStr.trim());
            } catch (NumberFormatException e) {
                throw new BusinessException("考试ID格式不正确");
            }

            // 3. 考试是否存在
            Exam exam = examDao.getById(examId);
            if (exam == null) {
                throw new BusinessException("考试不存在");
            }

            // 4. 状态校验：必须已结束（status=2）；已清理（status=3）不允许重复操作
            if (exam.getStatus() == 3) {
                throw new BusinessException("考试已清理，不能重复操作");
            }
            if (exam.getStatus() != 2) {
                throw new BusinessException("考试未结束，不能清理");
            }

            // 5. 必须先打包下载过答卷（paper_downloaded=1）
            if (exam.getPaperDownloaded() != 1) {
                throw new BusinessException("请先下载答卷打包后再清理");
            }

            // 6. 教师清理权限：管理员始终可清；教师受 allow_teacher_clean 配置控制
            boolean isAdmin = AuthUtil.isAdmin(session);
            int allowTeacherClean = systemConfigDao.getInt("allow_teacher_clean", 0);
            if (!isAdmin && allowTeacherClean != 1) {
                result.put("code", 403);
                result.put("msg", "当前配置不允许教师清理考试");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            // 7. 删除数据库记录（顺序：通知 → 提交记录 → 登录绑定 → 名单）
            noticeDao.deleteByExamId(examId);
            submissionDao.deleteByExamId(examId);
            loginBindDao.deleteByExamId(examId);
            studentDao.deleteByExamId(examId);

            // 8. 考试状态置为 3（已清理）
            int cleaned = examDao.markCleaned(examId);
            if (cleaned <= 0) {
                throw new BusinessException("考试状态更新失败，请重试");
            }

            // 9. 删除文件：试卷目录 + 答卷目录（文件缺失容错跳过）
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");

            File paperDir = new File(basePath + File.separator + "exam_files" + File.separator + examId + File.separator + "paper");
            File examFileDir = new File(basePath + File.separator + "exam_files" + File.separator + examId);
            File answerDir = new File(basePath + File.separator + examId);

            deleteRecursively(paperDir);
            deleteRecursively(examFileDir);
            deleteRecursively(answerDir);

            log.info("考试清理成功, examId={}, operator={}", examId, operator);
            result.put("code", 200);
            result.put("msg", "清理成功");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (BusinessException e) {
            log.warn("考试清理业务受限: {}, examId={}", e.getMessage(), examIdStr);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            log.error("考试清理发生系统异常, examId={}, operator={}", examIdStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }

    // 递归删除目录/文件，缺失或删除失败只记 WARN，不抛异常中断主流程
    private void deleteRecursively(File dir) {
        if (dir == null || !dir.exists()) {
            return;
        }
        File[] children = dir.listFiles();
        if (children != null) {
            for (File f : children) {
                if (f.isDirectory()) {
                    deleteRecursively(f);
                } else if (!f.delete()) {
                    log.warn("删除文件失败: {}", f.getAbsolutePath());
                }
            }
        }
        if (!dir.delete()) {
            log.warn("删除目录失败: {}", dir.getAbsolutePath());
        }
    }
}