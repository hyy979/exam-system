package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExamMonitorServletTest {

    private final StudentDao studentDao = EasyMock.createNiceMock(StudentDao.class);
    private final LoginBindDao bindDao = EasyMock.createNiceMock(LoginBindDao.class);
    private final SubmissionDao subDao = EasyMock.createNiceMock(SubmissionDao.class);
    private final ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);

    private ExamMonitorServlet servlet() {
        ExamMonitorServlet s = new ExamMonitorServlet();
        setField(s, "studentDao", studentDao);
        setField(s, "loginBindDao", bindDao);
        setField(s, "submissionDao", subDao);
        setField(s, "examDao", examDao);
        return s;
    }

    private Exam exam(int id, int status) {
        Exam e = new Exam();
        e.setId(id);
        e.setName("期中考试");
        e.setStatus(status);
        return e;
    }

    private Student student(int id, String no, String name) {
        Student s = new Student();
        s.setId(id);
        s.setStudentNo(no);
        s.setName(name);
        s.setClassName("计科1班");
        return s;
    }

    @Test
    public void testForbiddenForNullSessionAndStudent() throws Exception {
        ExamMonitorServlet s = servlet();
        Exchange ex1 = exchange(null, "/exam-system/api/exam/statistics");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":403"));

        Exchange ex2 = exchange(studentUser(1, "2023001", "张三"), "/exam-system/api/exam/statistics");
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("仅教师或管理员可访问"));
    }

    @Test
    public void testUnknownPathAndNumberFormat() throws Exception {
        ExamMonitorServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/exam/unknown");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":404"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/exam/statistics", params("examId", "abc"));
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("参数格式不正确"));
    }

    @Test
    public void testStatisticsValidationAndSuccess() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(studentDao.listByExamId(10)).andReturn(Arrays.asList(student(1, "2023001", "张三"), student(2, "2023002", "李四"))).anyTimes();
        EasyMock.expect(bindDao.countStudentByExamId(10)).andReturn(1).anyTimes();
        EasyMock.expect(subDao.listByExamId(10)).andReturn(Collections.singletonList(new Submission())).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao, subDao);
        ExamMonitorServlet s = servlet();

        Exchange ex0 = exchange(adminUser(), "/exam-system/api/exam/statistics");
        s.doGet(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("examId 不能为空"));

        Exchange exNull = exchange(adminUser(), "/exam-system/api/exam/statistics", params("examId", "99"));
        s.doGet(exNull.req, exNull.resp);
        assertTrue(exNull.body().contains("考试不存在"));

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/exam/statistics", params("examId", "10"));
        s.doGet(ex1.req, ex1.resp);
        String body = ex1.body();
        assertTrue(body.contains("\"code\":200") && body.contains("\"shouldCount\":2")
                && body.contains("\"loggedInCount\":1") && body.contains("\"submittedCount\":1")
                && body.contains("\"notLoginCount\":1") && body.contains("\"notSubmitCount\":1"));
    }

    @Test
    public void testMonitorFiltersAndTimeFormats() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        Student s1 = student(1, "2023001", "张三");
        Student s2 = student(2, "2023002", "李四");
        EasyMock.expect(studentDao.listByExamId(10)).andReturn(Arrays.asList(s1, s2)).anyTimes();
        LoginBind bind = new LoginBind();
        bind.setStudentId(1);
        bind.setIpAddress("10.0.0.1");
        bind.setLoginTime(LocalDateTime.of(2026, 12, 17, 9, 0, 0));
        EasyMock.expect(bindDao.listByExamId(10)).andReturn(Collections.singletonList(bind)).anyTimes();
        Submission sub = new Submission();
        sub.setStudentId(1);
        sub.setSubmitTime(new Timestamp(System.currentTimeMillis()));
        EasyMock.expect(subDao.listByExamId(10)).andReturn(Collections.singletonList(sub)).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao, subDao);
        ExamMonitorServlet s = servlet();

        Exchange ex0 = exchange(teacherUser(), "/exam-system/api/exam/monitor");
        s.doGet(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("examId 不能为空"));

        Exchange exBad = exchange(teacherUser(), "/exam-system/api/exam/monitor", params("examId", "10", "filter", "bad"));
        s.doGet(exBad.req, exBad.resp);
        assertTrue(exBad.body().contains("filter 取值不合法"));

        Exchange exNoExam = exchange(teacherUser(), "/exam-system/api/exam/monitor", params("examId", "99"));
        s.doGet(exNoExam.req, exNoExam.resp);
        assertTrue(exNoExam.body().contains("考试不存在"));

        for (String f : new String[]{"all", "login", "nologin", "submitted", "unsubmitted", ""}) {
            Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/monitor", params("examId", "10", "filter", f));
            s.doGet(ex.req, ex.resp);
            String body = ex.body();
            assertTrue(body.contains("\"code\":200"), "filter=" + f + " body=" + body);
            if ("login".equals(f) || "submitted".equals(f) || "all".equals(f) || "".equals(f)) {
                assertTrue(body.contains("10.0.0.1") && body.contains("张三"));
            }
            if ("nologin".equals(f)) {
                assertTrue(body.contains("李四") && !body.contains("10.0.0.1"));
            }
            if ("unsubmitted".equals(f)) {
                assertTrue(body.contains("李四") && body.contains("\"submitted\":false"));
            }
        }
    }

    @Test
    public void testUnbindBranches() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(examDao.getById(11)).andReturn(exam(11, 2)).anyTimes();
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.deleteByExamAndStudent(10, 1)).andReturn(1).anyTimes();
        EasyMock.expect(bindDao.deleteByExamAndStudent(10, 2)).andReturn(0).anyTimes();
        EasyMock.replay(examDao, bindDao);
        ExamMonitorServlet s = servlet();

        Exchange exMiss = exchange(teacherUser(), "/exam-system/api/exam/unbindStudent", params("examId", "10"));
        s.doPost(exMiss.req, exMiss.resp);
        assertTrue(exMiss.body().contains("均不能为空"));

        Exchange exNo = exchange(teacherUser(), "/exam-system/api/exam/unbindStudent", params("examId", "99", "studentId", "1"));
        s.doPost(exNo.req, exNo.resp);
        assertTrue(exNo.body().contains("考试不存在"));

        Exchange exEnd = exchange(teacherUser(), "/exam-system/api/exam/unbindStudent", params("examId", "11", "studentId", "1"));
        s.doPost(exEnd.req, exEnd.resp);
        assertTrue(exEnd.body().contains("考试已结束"));

        Exchange exZero = exchange(teacherUser(), "/exam-system/api/exam/unbindStudent", params("examId", "10", "studentId", "2"));
        s.doPost(exZero.req, exZero.resp);
        assertTrue(exZero.body().contains("没有登录记录"));

        Exchange exOk = exchange(teacherUser(), "/exam-system/api/exam/unbindStudent", params("examId", "10", "studentId", "1"));
        s.doPost(exOk.req, exOk.resp);
        assertTrue(exOk.body().contains("已解除锁定") && exOk.body().contains("\"rows\":1"));
    }

    @Test
    public void testBindListAndTimeFormats() throws Exception {
        Map<String, Object> row1 = new HashMap<>();
        row1.put("studentId", 1);
        row1.put("studentNo", "2023001");
        row1.put("studentName", "张三");
        row1.put("className", "计科1班");
        row1.put("ipAddress", "10.0.0.1");
        row1.put("loginTime", new Timestamp(1700000000000L));
        Map<String, Object> row2 = new HashMap<>();
        row2.put("studentId", 2);
        row2.put("studentNo", "2023002");
        row2.put("studentName", "李四");
        row2.put("loginTime", "2026-12-17 10:00:00");
        EasyMock.expect(bindDao.listBindDetail(10, "10.0.0.1", "2023001"))
                .andReturn(Arrays.asList(row1, row2)).anyTimes();
        EasyMock.replay(bindDao);
        ExamMonitorServlet s = servlet();

        Exchange exMiss = exchange(teacherUser(), "/exam-system/api/exam/bindList");
        s.doGet(exMiss.req, exMiss.resp);
        assertTrue(exMiss.body().contains("examId 不能为空"));

        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/bindList",
                params("examId", "10", "ip", "10.0.0.1", "studentNo", "2023001"));
        s.doGet(ex.req, ex.resp);
        String body = ex.body();
        assertTrue(body.contains("\"code\":200") && body.contains("张三") && body.contains("李四")
                && body.contains("\"total\":2") && body.contains("2026-12-17 10:00:00"));
    }

    @Test
    public void testMonitorNullTimeAndExceptionReturns500() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(studentDao.listByExamId(10)).andReturn(Collections.singletonList(student(1, "2023001", "张三"))).anyTimes();
        EasyMock.expect(bindDao.listByExamId(10)).andReturn(Collections.singletonList(new LoginBind())).anyTimes();
        EasyMock.expect(subDao.listByExamId(10)).andReturn(Collections.singletonList(new Submission())).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao, subDao);
        ExamMonitorServlet s = servlet();

        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/monitor",
                params("examId", "10"));
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"loginTime\":null") && ex.body().contains("\"submitTime\":null"));

        EasyMock.reset(examDao);
        EasyMock.expect(examDao.getById(10)).andThrow(new RuntimeException("boom")).anyTimes();
        EasyMock.replay(examDao);
        Exchange ex500 = exchange(teacherUser(), "/exam-system/api/exam/statistics", params("examId", "10"));
        s.doGet(ex500.req, ex500.resp);
        assertTrue(ex500.body().contains("\"code\":500"));
    }
}