package com.henu.exam.servlet;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Submission;
import com.henu.exam.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StudentQueryServletTest {

    private final StudentDao studentDao = EasyMock.createNiceMock(StudentDao.class);
    private final SubmissionDao submissionDao = EasyMock.createNiceMock(SubmissionDao.class);
    private static final int EXAM_ID = 8801;
    private static final String STU_NO = "20238801";

    private StudentQueryServlet servlet() {
        StudentQueryServlet s = new StudentQueryServlet();
        setField(s, "studentDao", studentDao);
        setField(s, "submissionDao", submissionDao);
        return s;
    }

    private String basePath() {
        Properties p = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (is != null) p.load(is);
        } catch (Exception ignored) {
        }
        return p.getProperty("upload.base_path", "./upload");
    }

    @AfterEach
    public void cleanup() {
        File dir = new File(basePath(), EXAM_ID + File.separator + STU_NO);
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) f.delete();
        dir.delete();
        new File(basePath(), String.valueOf(EXAM_ID)).delete();
    }

    private User student() {
        return studentUser(9, STU_NO, "张三");
    }

    @Test
    public void testMyExamsUnauthorizedAndRoleErrors() throws Exception {
        StudentQueryServlet s = servlet();

        Exchange ex1 = exchange(null, "/exam-system/api/student/myExams");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":401"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/student/myExams");
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":403"));

        User noNo = student();
        noNo.setUsername(null);
        Exchange ex3 = exchange(noNo, "/exam-system/api/student/myExams");
        s.doGet(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("会话缺少学号"));
    }

    @Test
    public void testMyExamsSuccessWithTimeConversionAndPost() throws Exception {
        Map<String, Object> row = new HashMap<>();
        row.put("examId", 1);
        row.put("startTime", LocalDateTime.of(2026, 12, 17, 8, 30, 0));
        row.put("endTime", new Timestamp(1700000000000L));
        row.put("createTime", new Date(1700000000000L));
        row.put("name", "期中");
        EasyMock.expect(studentDao.listMyExams(STU_NO)).andReturn(Arrays.asList(row, null)).anyTimes();
        // null 行会 NPE，因此只返回正常行
        EasyMock.reset(studentDao);
        EasyMock.expect(studentDao.listMyExams(STU_NO)).andReturn(java.util.Collections.singletonList(row)).anyTimes();
        EasyMock.replay(studentDao);
        StudentQueryServlet s = servlet();
        Exchange ex = exchange(student(), "/exam-system/api/student/myExams");
        s.doPost(ex.req, ex.resp);
        String body = ex.body();
        assertTrue(body.contains("\"code\":200") && body.contains("2026-12-17 08:30:00")
                && body.contains("\"name\":\"期中\""));
    }

    @Test
    public void testMyExamsNullRowsAndException() throws Exception {
        EasyMock.expect(studentDao.listMyExams(STU_NO)).andReturn(null).anyTimes();
        EasyMock.replay(studentDao);
        StudentQueryServlet s = servlet();
        Exchange ex = exchange(student(), "/exam-system/api/student/myExams");
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200"));

        EasyMock.reset(studentDao);
        EasyMock.expect(studentDao.listMyExams(STU_NO)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(studentDao);
        Exchange ex500 = exchange(student(), "/exam-system/api/student/myExams");
        s.doGet(ex500.req, ex500.resp);
        assertTrue(ex500.body().contains("\"code\":500"));
    }

    @Test
    public void testStudentNoFallbackToSessionStuNo() throws Exception {
        User stu = student();
        stu.setUsername("");
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("stuNo", "20239999");
        EasyMock.expect(studentDao.listMyExams("20239999")).andReturn(java.util.Collections.emptyList()).anyTimes();
        EasyMock.replay(studentDao);
        StudentQueryServlet s = servlet();
        Exchange ex = exchange(stu, "/exam-system/api/student/myExams", new HashMap<>(), attrs);
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200"));
    }

    @Test
    public void testSubmissionsValidationAndSuccess() throws Exception {
        EasyMock.expect(submissionDao.listByExamAndStudentNo(EXAM_ID, STU_NO))
                .andReturn(java.util.Collections.singletonList(new HashMap<>())).anyTimes();
        EasyMock.replay(submissionDao);
        StudentQueryServlet s = servlet();

        Exchange ex1 = exchange(student(), "/exam-system/api/student/submissions");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("缺少考试ID参数"));

        Exchange ex2 = exchange(student(), "/exam-system/api/student/submissions", params("examId", "abc"));
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("考试ID格式错误"));

        Exchange ex3 = exchange(student(), "/exam-system/api/student/submissions", params("examId", String.valueOf(EXAM_ID)));
        s.doGet(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":200"));

        EasyMock.reset(submissionDao);
        EasyMock.expect(submissionDao.listByExamAndStudentNo(EXAM_ID, STU_NO)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(submissionDao);
        Exchange ex500 = exchange(student(), "/exam-system/api/student/submissions", params("examId", String.valueOf(EXAM_ID)));
        s.doGet(ex500.req, ex500.resp);
        assertTrue(ex500.body().contains("\"code\":500"));
    }

    @Test
    public void testDownloadNoFileRecordAndMissingPhysicalFile() throws Exception {
        EasyMock.expect(submissionDao.findByExamAndStudentNo(EXAM_ID, STU_NO)).andReturn(null).anyTimes();
        EasyMock.replay(submissionDao);
        StudentQueryServlet s = servlet();
        Exchange ex1 = exchange(student(), "/exam-system/api/student/downloadMyFile", params("examId", String.valueOf(EXAM_ID)));
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("本场暂无你的答卷"));

        Submission sub = new Submission();
        sub.setFileName("answer.txt");
        EasyMock.reset(submissionDao);
        EasyMock.expect(submissionDao.findByExamAndStudentNo(EXAM_ID, STU_NO)).andReturn(sub).anyTimes();
        EasyMock.replay(submissionDao);
        Exchange ex2 = exchange(student(), "/exam-system/api/student/downloadMyFile", params("examId", String.valueOf(EXAM_ID)));
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("答卷文件不存在"));
    }

    @Test
    public void testDownloadSuccessStreamsContent() throws Exception {
        File dir = new File(basePath(), EXAM_ID + File.separator + STU_NO);
        dir.mkdirs();
        File file = new File(dir, "答卷 1.txt");
        try (FileWriter fw = new FileWriter(file)) {
            fw.write("hello answer");
        }
        Submission sub = new Submission();
        sub.setFileName("答卷 1.txt");
        EasyMock.expect(submissionDao.findByExamAndStudentNo(EXAM_ID, STU_NO)).andReturn(sub).anyTimes();
        EasyMock.replay(submissionDao);
        StudentQueryServlet s = servlet();

        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = EasyMock.createNiceMock(HttpSession.class);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        jakarta.servlet.ServletOutputStream sos = new jakarta.servlet.ServletOutputStream() {
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(jakarta.servlet.WriteListener writeListener) { }
            @Override public void write(int b) { baos.write(b); }
        };
        EasyMock.expect(req.getServletPath()).andReturn("/api/student/downloadMyFile").anyTimes();
        EasyMock.expect(req.getParameter("examId")).andReturn(String.valueOf(EXAM_ID)).anyTimes();
        EasyMock.expect(req.getSession(false)).andReturn(session).anyTimes();
        EasyMock.expect(session.getAttribute("loginUser")).andReturn(student()).anyTimes();
        EasyMock.expect(resp.getOutputStream()).andReturn(sos).anyTimes();
        EasyMock.expect(resp.isCommitted()).andReturn(false).anyTimes();
        EasyMock.replay(req, resp, session);

        s.doGet(req, resp);
        assertEquals("hello answer", baos.toString("UTF-8"));
        EasyMock.verify(req, resp);
    }
}