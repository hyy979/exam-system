package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ScoreListServletTest {

    private final SubmissionDao submissionDao = EasyMock.createNiceMock(SubmissionDao.class);
    private final ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);

    private ScoreListServlet servlet() {
        ScoreListServlet s = new ScoreListServlet();
        setField(s, "submissionDao", submissionDao);
        setField(s, "examDao", examDao);
        return s;
    }

    private Exam exam() {
        Exam e = new Exam();
        e.setId(10);
        e.setName("期中");
        e.setStatus(2);
        return e;
    }

    @Test
    public void testPermissionAndParamValidation() throws Exception {
        ScoreListServlet s = servlet();
        Exchange ex0 = exchange(null, "/exam-system/api/exam/scoreList");
        s.doGet(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("\"code\":403"));

        Exchange exStu = exchange(studentUser(1, "2023001", "张三"), "/exam-system/api/exam/scoreList", params("examId", "10"));
        s.doGet(exStu.req, exStu.resp);
        assertTrue(exStu.body().contains("仅教师或管理员可访问"));

        Exchange exMiss = exchange(teacherUser(), "/exam-system/api/exam/scoreList");
        s.doGet(exMiss.req, exMiss.resp);
        assertTrue(exMiss.body().contains("examId 不能为空"));

        Exchange exBad = exchange(teacherUser(), "/exam-system/api/exam/scoreList", params("examId", "abc"));
        s.doGet(exBad.req, exBad.resp);
        assertTrue(exBad.body().contains("examId 格式不正确"));
    }

    @Test
    public void testExamNotFoundAndException() throws Exception {
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.replay(examDao);
        ScoreListServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/scoreList", params("examId", "99"));
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("考试不存在"));

        EasyMock.reset(examDao);
        EasyMock.expect(examDao.getById(10)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(examDao);
        Exchange ex500 = exchange(adminUser(), "/exam-system/api/exam/scoreList", params("examId", "10"));
        s.doGet(ex500.req, ex500.resp);
        assertTrue(ex500.body().contains("\"code\":500"));
    }

    @Test
    public void testSuccessWithMixedRowsAndTimeFormats() throws Exception {
        Map<String, Object> r1 = new HashMap<>();
        r1.put("studentId", 1);
        r1.put("studentNo", "2023001");
        r1.put("studentName", "张三");
        r1.put("className", "计科1班");
        r1.put("submissionId", 100);
        r1.put("submitTime", new Timestamp(1700000000000L));
        r1.put("score", new BigDecimal("88.5"));

        Map<String, Object> r2 = new HashMap<>();
        r2.put("studentId", 2);
        r2.put("studentNo", "2023002");
        r2.put("studentName", "李四");
        r2.put("submissionId", 101);
        r2.put("submitTime", LocalDateTime.of(2026, 12, 17, 9, 0, 5));
        r2.put("score", null);

        Map<String, Object> r3 = new HashMap<>();
        r3.put("studentId", 3);
        r3.put("studentNo", "2023003");
        r3.put("studentName", "王五");
        r3.put("submissionId", null);
        r3.put("submitTime", "already-string");
        r3.put("score", null);

        Map<String, Object> r4 = new HashMap<>();
        r4.put("studentId", 4);
        r4.put("studentNo", "2023004");
        r4.put("studentName", "赵六");
        r4.put("submissionId", null);
        r4.put("submitTime", null);
        r4.put("score", null);

        List<Map<String, Object>> rows = new ArrayList<>(Arrays.asList(r1, r2, r3, r4));
        EasyMock.expect(examDao.getById(10)).andReturn(exam()).anyTimes();
        EasyMock.expect(submissionDao.listScoresByExam(10)).andReturn(rows).anyTimes();
        EasyMock.replay(examDao, submissionDao);
        ScoreListServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/scoreList", params("examId", "10"));
        s.doGet(ex.req, ex.resp);
        String body = ex.body();
        assertTrue(body.contains("\"code\":200") && body.contains("\"total\":4")
                && body.contains("\"submittedCount\":2") && body.contains("\"gradedCount\":1")
                && body.contains("88.5") && body.contains("already-string"));
    }
}