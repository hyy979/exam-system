package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class CleanExamServletTest {

    private String runClean(User loginUser, String examId, Exam exam,
                            int allowTeacherClean, int markCleanedRows) throws Exception {
        CleanExamServlet servlet = new CleanExamServlet();

        ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);
        SubmissionDao submissionDao = EasyMock.createNiceMock(SubmissionDao.class);
        LoginBindDao loginBindDao = EasyMock.createNiceMock(LoginBindDao.class);
        StudentDao studentDao = EasyMock.createNiceMock(StudentDao.class);
        SystemConfigDao systemConfigDao = EasyMock.createNiceMock(SystemConfigDao.class);

        if (examId != null && !examId.trim().isEmpty()) {
            try {
                int id = Integer.parseInt(examId.trim());
                EasyMock.expect(examDao.getById(id)).andReturn(exam).anyTimes();
                EasyMock.expect(examDao.markCleaned(id)).andReturn(markCleanedRows).anyTimes();
            } catch (NumberFormatException ignored) {
            }
        }
        EasyMock.expect(systemConfigDao.getInt("allow_teacher_clean", 0))
                .andReturn(allowTeacherClean).anyTimes();

        EasyMock.replay(examDao, submissionDao, loginBindDao, studentDao, systemConfigDao);

        setField(servlet, "examDao", examDao);
        setField(servlet, "submissionDao", submissionDao);
        setField(servlet, "loginBindDao", loginBindDao);
        setField(servlet, "studentDao", studentDao);
        setField(servlet, "systemConfigDao", systemConfigDao);

        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = EasyMock.createNiceMock(HttpSession.class);

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();
        EasyMock.expect(req.getParameter("examId")).andReturn(examId).anyTimes();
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

    private User teacher() {
        User u = new User();
        u.setId(2);
        u.setUsername("t002");
        u.setName("王老师");
        u.setRole(2);
        u.setIsAdmin(0);
        return u;
    }

    private User admin() {
        User u = new User();
        u.setId(1);
        u.setUsername("admin");
        u.setName("系统管理员");
        u.setRole(1);
        u.setIsAdmin(1);
        return u;
    }

    private User student() {
        User u = new User();
        u.setId(3);
        u.setUsername("2023001");
        u.setName("张三");
        u.setRole(3);
        u.setIsAdmin(0);
        return u;
    }

    private Exam endedDownloadedExam() {
        Exam e = new Exam();
        e.setId(1);
        e.setStatus(2);
        e.setPaperDownloaded(1);
        return e;
    }

    @Test
    public void testNoLogin() throws Exception {
        String json = runClean(null, "1", endedDownloadedExam(), 0, 1);
        assertTrue(json.contains("\"code\":403"));
        assertTrue(json.contains("仅教师或管理员可访问"));
    }

    @Test
    public void testStudentForbidden() throws Exception {
        String json = runClean(student(), "1", endedDownloadedExam(), 0, 1);
        assertTrue(json.contains("\"code\":403"));
        assertTrue(json.contains("仅教师或管理员可访问"));
    }

    @Test
    public void testMissingExamId() throws Exception {
        String json = runClean(teacher(), null, null, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("缺少考试ID参数"));
    }

    @Test
    public void testInvalidExamId() throws Exception {
        String json = runClean(teacher(), "abc", null, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试ID格式不正确"));
    }

    @Test
    public void testExamNotFound() throws Exception {
        String json = runClean(teacher(), "1", null, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试不存在"));
    }

    @Test
    public void testAlreadyCleaned() throws Exception {
        Exam exam = endedDownloadedExam();
        exam.setStatus(3);
        String json = runClean(teacher(), "1", exam, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试已清理，不能重复操作"));
    }

    @Test
    public void testNotEnded() throws Exception {
        Exam exam = endedDownloadedExam();
        exam.setStatus(1);
        String json = runClean(teacher(), "1", exam, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试未结束，不能清理"));
    }

    @Test
    public void testNotDownloaded() throws Exception {
        Exam exam = endedDownloadedExam();
        exam.setPaperDownloaded(0);
        String json = runClean(teacher(), "1", exam, 0, 1);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("请先下载答卷打包后再清理"));
    }

    @Test
    public void testTeacherNotAllowed() throws Exception {
        String json = runClean(teacher(), "1", endedDownloadedExam(), 0, 1);
        assertTrue(json.contains("\"code\":403"));
        assertTrue(json.contains("当前配置不允许教师清理考试"));
    }

    @Test
    public void testTeacherAllowedSuccess() throws Exception {
        String json = runClean(teacher(), "1", endedDownloadedExam(), 1, 1);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("清理成功"));
    }

    @Test
    public void testAdminSuccess() throws Exception {
        String json = runClean(admin(), "1", endedDownloadedExam(), 0, 1);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("清理成功"));
    }
}