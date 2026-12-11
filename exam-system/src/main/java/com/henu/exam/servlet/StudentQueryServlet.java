package com.henu.exam.servlet;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * 学生端查询接口（#47）
 * GET /api/student/myExams              本人可参加的考试
 * GET /api/student/submissions?examId=  本人该场提交记录
 * GET /api/student/downloadMyFile?examId= 下载本人该场最后一份答卷
 * 三个地址仅 role=3 可访问，学号一律从 session 取，不接受前端传学号。
 */
public class StudentQueryServlet extends HttpServlet {

    private final StudentDao studentDao = new StudentDao();
    private final SubmissionDao submissionDao = new SubmissionDao();
    private static final Logger log = LogUtil.getLogger(StudentQueryServlet.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/api/student/downloadMyFile".equals(path)) {
            downloadMyFile(req, resp);
        } else if ("/api/student/submissions".equals(path)) {
            listSubmissions(req, resp);
        } else {
            listMyExams(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        doGet(req, resp);
    }

    // ---------- 我的考试 ----------
    private void listMyExams(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String studentNo = currentStudentNo(req, resp);
        if (studentNo == null) {
            return;
        }
        try {
            List<Map<String, Object>> list = studentDao.listMyExams(studentNo);
            writeJson(resp, 200, "查询成功", convertRows(list));
        } catch (Exception e) {
            log.error("查询学生考试列表失败, studentNo=" + studentNo, e);
            writeJson(resp, 500, "系统繁忙，请稍后重试", null);
        }
    }

    // ---------- 我的提交记录 ----------
    private void listSubmissions(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String studentNo = currentStudentNo(req, resp);
        if (studentNo == null) {
            return;
        }
        Integer examId = parseIntParam(req.getParameter("examId"), resp);
        if (examId == null) {
            return;
        }
        try {
            List<Map<String, Object>> list = submissionDao.listByExamAndStudentNo(examId, studentNo);
            writeJson(resp, 200, "查询成功", convertRows(list));
        } catch (Exception e) {
            log.error("查询学生提交记录失败, examId=" + examId + ", studentNo=" + studentNo, e);
            writeJson(resp, 500, "系统繁忙，请稍后重试", null);
        }
    }

    // ---------- 下载本人答卷 ----------
    private void downloadMyFile(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String studentNo = currentStudentNo(req, resp);
        if (studentNo == null) {
            return;
        }
        Integer examId = parseIntParam(req.getParameter("examId"), resp);
        if (examId == null) {
            return;
        }
        try {
            Submission sub = submissionDao.findByExamAndStudentNo(examId, studentNo);
            if (sub == null || sub.getFileName() == null || sub.getFileName().trim().isEmpty()) {
                writeJson(resp, 404, "本场暂无你的答卷", null);
                return;
            }

            File file = new File(uploadBasePath(),
                    examId + File.separator + studentNo + File.separator + sub.getFileName());
            if (!file.exists() || !file.isFile()) {
                log.warn("答卷文件缺失, examId={}, studentNo={}, path={}", examId, studentNo, file.getAbsolutePath());
                writeJson(resp, 404, "答卷文件不存在，请联系监考教师", null);
                return;
            }

            String encoded = URLEncoder.encode(sub.getFileName(), StandardCharsets.UTF_8.name()).replace("+", "%20");
            resp.setContentType("application/octet-stream");
            resp.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encoded);
            resp.setContentLengthLong(file.length());
            try (InputStream in = new FileInputStream(file);
                 OutputStream out = resp.getOutputStream()) {
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                }
            }
            log.info("学生下载本人答卷, examId={}, studentNo={}, fileName={}", examId, studentNo, sub.getFileName());
        } catch (Exception e) {
            log.error("学生下载答卷失败, examId=" + examId + ", studentNo=" + studentNo, e);
            if (!resp.isCommitted()) {
                writeJson(resp, 500, "系统繁忙，请稍后重试", null);
            }
        }
    }

    // ---------- 公共方法 ----------

    /** 取当前登录学生学号；未登录/非学生直接写响应并返回 null */
    private String currentStudentNo(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        User loginUser = (session == null) ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            writeJson(resp, 401, "未登录，请先登录", null);
            return null;
        }
        Integer role = loginUser.getRole();
        if (role == null || role != 3) {
            writeJson(resp, 403, "仅学生可访问", null);
            return null;
        }
        String no = loginUser.getUsername();
        if (no == null || no.trim().isEmpty()) {
            Object stuNo = session.getAttribute("stuNo");
            no = (stuNo == null) ? null : String.valueOf(stuNo);
        }
        if (no == null || no.trim().isEmpty()) {
            writeJson(resp, 400, "会话缺少学号，请重新登录", null);
            return null;
        }
        return no;
    }

    private Integer parseIntParam(String raw, HttpServletResponse resp) throws IOException {
        if (raw == null || raw.trim().isEmpty()) {
            writeJson(resp, 400, "缺少考试ID参数", null);
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            writeJson(resp, 400, "考试ID格式错误", null);
            return null;
        }
    }

    /** 统一把 queryList 出来的时间对象格式化成字符串，前端不用再 parse */
    private List<Map<String, Object>> convertRows(List<Map<String, Object>> rows) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (rows == null) {
            return result;
        }
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            for (Map.Entry<String, Object> entry : row.entrySet()) {
                item.put(entry.getKey(), convertValue(entry.getValue()));
            }
            result.add(item);
        }
        return result;
    }

    private Object convertValue(Object v) {
        if (v instanceof LocalDateTime) {
            return ((LocalDateTime) v).format(FMT);
        }
        if (v instanceof java.sql.Timestamp) {
            return ((java.sql.Timestamp) v).toLocalDateTime().format(FMT);
        }
        if (v instanceof java.util.Date) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format((java.util.Date) v);
        }
        return v;
    }

    /** 与 SubmitAnswerServlet 保持一致：upload.base_path，默认 ./upload */
    private String uploadBasePath() {
        Properties prop = new Properties();
        try (InputStream is = this.getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (is != null) {
                prop.load(is);
            }
        } catch (IOException e) {
            log.warn("读取 db.properties 失败，使用默认上传目录", e);
        }
        return prop.getProperty("upload.base_path", "./upload");
    }

    private void writeJson(HttpServletResponse resp, int code, String msg, Object data) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        if (data != null) {
            result.put("data", data);
        }
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}
