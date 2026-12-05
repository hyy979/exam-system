package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class DownloadPaperServlet extends HttpServlet {
    private ExamDao examDao = new ExamDao();
    private LoginBindDao loginBindDao = new LoginBindDao();
    private StudentDao studentDao = new StudentDao(); // 👈 新增：用于根据学号查学生

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        try {
            String examIdStr = req.getParameter("examId");
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }
            Integer examId = Integer.parseInt(examIdStr);

            Exam exam = examDao.getById(examId);
            if (exam == null || exam.getPaperFile() == null || exam.getPaperFile().trim().isEmpty()) {
                throw new BusinessException("该考试暂未上传试卷");
            }

            String uri = req.getRequestURI();
            boolean isStudent = uri.contains("/api/student/");

            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("loginUser") == null) {
                result.put("code", 401);
                result.put("msg", "请先登录");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            User loginUser = (User) session.getAttribute("loginUser");

            // 2. 学生端：校验 IP 绑定
            if (isStudent) {
                // 天坑修复：User 里的 ID 是用户表 ID，必须通过学号去 student 表查出真实的 studentId
                Student student = studentDao.findByExamIdAndNo(examId, loginUser.getUsername());
                if (student == null) {
                    throw new BusinessException("您不在本场考试的名单中");
                }

                if (!loginBindDao.checkBind(examId, student.getId())) {
                    throw new BusinessException("未绑定 IP，不允许下载试卷，请联系监考老师");
                }
            } else {
                // 3. 教师端：校验权限
                if (!AuthUtil.isStaff(session)) {
                    result.put("code", 403);
                    result.put("msg", "无权限访问");
                    resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                    return;
                }
            }

            // 4. 读取配置路径
            Properties prop = new Properties();
            try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
                prop.load(is);
            }
            String basePath = prop.getProperty("upload.base_path", "./upload");

            File paperFile = new File(basePath + File.separator + "exam_files" + File.separator + examId + File.separator + "paper" + File.separator + exam.getPaperFile());
            if (!paperFile.exists()) {
                throw new BusinessException("试卷文件不存在，请联系管理员");
            }

            // 5. 解决中文文件名乱码
            String fileName = URLEncoder.encode(exam.getPaperFile(), "UTF-8").replaceAll("\\+", "%20");
            resp.setContentType("application/octet-stream");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

            // 6. 流式输出
            try (FileInputStream fis = new FileInputStream(paperFile); OutputStream out = resp.getOutputStream()) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = fis.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                out.flush();
            }

        } catch (BusinessException e) {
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
}
