package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class SubmitAnswerServletTest {

    private static final int EXAM_ID = 999;
    private static final String STUDENT_NO = "2023001";
    private static final String BASE_PATH = readBasePath();

    private static String readBasePath() {
        try {
            Properties p = new Properties();
            try (InputStream is = SubmitAnswerServletTest.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (is != null) {
                    p.load(is);
                }
            }
            return p.getProperty("upload.base_path", "./upload");
        } catch (Exception e) {
            return "./upload";
        }
    }

    @AfterEach
    public void cleanUploadDir() {
        deleteRecursively(new File(BASE_PATH, EXAM_ID + File.separator + STUDENT_NO));
        deleteRecursively(new File(BASE_PATH, String.valueOf(EXAM_ID)));
    }

    private void deleteRecursively(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursively(c);
        }
        f.delete();
    }

    private String runSubmit(User loginUser, String examId, Part part,
                             Exam exam, Student student,
                             int maxSizeBytes) throws Exception {
        SubmitAnswerServlet servlet = new SubmitAnswerServlet();

        ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);
        StudentDao studentDao = EasyMock.createNiceMock(StudentDao.class);
        SubmissionDao submissionDao = EasyMock.createNiceMock(SubmissionDao.class);
        SystemConfigDao systemConfigDao = EasyMock.createNiceMock(SystemConfigDao.class);

        if (examId != null && !examId.isEmpty()) {
            try {
                int id = Integer.parseInt(examId.trim());
                EasyMock.expect(examDao.getById(id)).andReturn(exam).anyTimes();
            } catch (NumberFormatException ignored) {
            }
        }
        if (exam != null && student == null) {
            EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STUDENT_NO)).andReturn(null).anyTimes();
        } else if (student != null) {
            EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STUDENT_NO)).andReturn(student).anyTimes();
        }
        EasyMock.expect(systemConfigDao.getInt("upload_max_size", 52428800)).andReturn(maxSizeBytes).anyTimes();
        if (submissionDao != null) {
            EasyMock.expect(submissionDao.insertOrUpdate(EasyMock.anyObject(Submission.class))).andReturn(1).anyTimes();
        }
        EasyMock.replay(examDao, studentDao, submissionDao, systemConfigDao);

        setField(servlet, "examDao", examDao);
        setField(servlet, "studentDao", studentDao);
        setField(servlet, "submissionDao", submissionDao);
        setField(servlet, "systemConfigDao", systemConfigDao);

        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = EasyMock.createNiceMock(HttpSession.class);

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();
        EasyMock.expect(req.getParameter("examId")).andReturn(examId).anyTimes();
        EasyMock.expect(req.getPart("file")).andReturn(part).anyTimes();
        EasyMock.expect(req.getRemoteAddr()).andReturn("127.0.0.1").anyTimes();
        if (loginUser != null) {
            EasyMock.expect(req.getSession(false)).andReturn(session).anyTimes();
            EasyMock.expect(session.getAttribute("loginUser")).andReturn(loginUser).anyTimes();
        } else {
            EasyMock.expect(req.getSession(false)).andReturn(null).anyTimes();
        }
        EasyMock.replay(req, resp, session);

        servlet.doPost(req, resp);
        pw.flush();
        return sw.toString();
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private User studentUser() {
        User u = new User();
        u.setId(1);
        u.setUsername(STUDENT_NO);
        u.setName("张三");
        u.setRole(3);
        u.setIsAdmin(0);
        return u;
    }

    private Exam runningExam() {
        Exam e = new Exam();
        e.setId(EXAM_ID);
        e.setStatus(1);
        return e;
    }

    private Student student() {
        Student s = new Student();
        s.setId(1);
        s.setStudentNo(STUDENT_NO);
        s.setName("张三");
        s.setExamId(EXAM_ID);
        return s;
    }

    @Test
    public void testNotLogin() throws Exception {
        String json = runSubmit(null, String.valueOf(EXAM_ID), null, runningExam(), null, 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("未登录"));
    }

    @Test
    public void testMissingExamId() throws Exception {
        String json = runSubmit(studentUser(), null, null, runningExam(), null, 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("缺少考试ID参数"));
    }

    @Test
    public void testInvalidExamIdFormat() throws Exception {
        String json = runSubmit(studentUser(), "abc", null, null, null, 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试ID格式错误"));
    }

    @Test
    public void testExamNotFoundOrNotRunning() throws Exception {
        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), null, null, null, 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试未开始或已结束"));
    }

    @Test
    public void testStudentNotInList() throws Exception {
        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), null, runningExam(), null, 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("您不在本场考试的名单中"));
    }

    @Test
    public void testEmptyFile() throws Exception {
        Part part = EasyMock.createNiceMock(Part.class);
        EasyMock.expect(part.getSize()).andReturn(0L).anyTimes();
        EasyMock.replay(part);

        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), part, runningExam(), student(), 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("请选择要上传的文件"));
    }

    @Test
    public void testFileTooLarge() throws Exception {
        int max = 2 * 1024 * 1024;
        Part part = EasyMock.createNiceMock(Part.class);
        EasyMock.expect(part.getSize()).andReturn(3L * 1024 * 1024).anyTimes();
        EasyMock.replay(part);

        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), part, runningExam(), student(), max);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("文件大小不能超过"));
    }

    @Test
    public void testWhitelistRejectExe() throws Exception {
        Part part = EasyMock.createNiceMock(Part.class);
        EasyMock.expect(part.getSize()).andReturn(100L).anyTimes();
        EasyMock.expect(part.getSubmittedFileName()).andReturn("test.exe").anyTimes();
        EasyMock.replay(part);

        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), part, runningExam(), student(), 52428800);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("仅支持上传"));
    }

    @Test
    public void testSubmitSuccess() throws Exception {
        byte[] data = "hello".getBytes(StandardCharsets.UTF_8);
        Part part = EasyMock.createNiceMock(Part.class);
        EasyMock.expect(part.getSize()).andReturn((long) data.length).anyTimes();
        EasyMock.expect(part.getSubmittedFileName()).andReturn("answer.pdf").anyTimes();
        EasyMock.expect(part.getInputStream()).andReturn(new ByteArrayServletInputStream(data)).anyTimes();
        EasyMock.replay(part);

        String json = runSubmit(studentUser(), String.valueOf(EXAM_ID), part, runningExam(), student(), 52428800);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("提交成功"));
    }

    static class ByteArrayServletInputStream extends ServletInputStream {
        private final ByteArrayInputStream in;

        ByteArrayServletInputStream(byte[] data) {
            this.in = new ByteArrayInputStream(data);
        }

        @Override
        public int read() throws IOException {
            return in.read();
        }

        @Override
        public boolean isFinished() {
            return in.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener readListener) {
        }
    }
}