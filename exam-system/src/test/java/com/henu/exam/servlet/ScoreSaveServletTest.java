package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Exam;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ScoreSaveServletTest {

    private final SubmissionDao submissionDao = EasyMock.createNiceMock(SubmissionDao.class);
    private final ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);

    private ScoreSaveServlet servlet() {
        ScoreSaveServlet s = new ScoreSaveServlet();
        setField(s, "submissionDao", submissionDao);
        setField(s, "examDao", examDao);
        return s;
    }

    private Exam exam(int status) {
        Exam e = new Exam();
        e.setId(10);
        e.setStatus(status);
        return e;
    }

    private String single(String examId, String studentId, String score) throws Exception {
        ScoreSaveServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/saveScore",
                params("examId", examId, "studentId", studentId, "score", score));
        s.doPost(ex.req, ex.resp);
        return ex.body();
    }

    private String batch(String examId, String scoresJson) throws Exception {
        ScoreSaveServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/exam/saveScores",
                params("examId", examId, "scores", scoresJson));
        s.doPost(ex.req, ex.resp);
        return ex.body();
    }

    @Test
    public void testForbiddenBranches() throws Exception {
        ScoreSaveServlet s = servlet();
        Exchange ex0 = exchange(null, "/exam-system/api/exam/saveScore");
        s.doPost(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("\"code\":403"));

        Exchange ex1 = exchange(studentUser(1, "2023001", "张三"), "/exam-system/api/exam/saveScore");
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("无权限操作"));
    }

    @Test
    public void testSingleMissingAndBadFormat() throws Exception {
        ScoreSaveServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/exam/saveScore", params("examId", "10"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("均不能为空"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/exam/saveScore", params("examId", "abc", "studentId", "1", "score", "90"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("参数格式不正确"));
    }

    @Test
    public void testSingleExamChecks() throws Exception {
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(examDao.getById(11)).andReturn(exam(1)).anyTimes();
        EasyMock.replay(examDao);
        assertTrue(single("99", "1", "90").contains("考试不存在"));
        assertTrue(single("11", "1", "90").contains("仅已结束的考试可以录入成绩"));
    }

    @Test
    public void testSingleScoreFormatValidation() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(2)).anyTimes();
        EasyMock.replay(examDao);
        assertTrue(single("10", "1", "abc").contains("成绩格式不正确"));
        assertTrue(single("10", "1", "-1").contains("成绩格式不正确"));
        assertTrue(single("10", "1", "101").contains("成绩格式不正确"));
        assertTrue(single("10", "1", "88.55").contains("成绩格式不正确"));
    }

    @Test
    public void testSingleSuccessAndNoSubmission() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(2)).anyTimes();
        EasyMock.expect(examDao.getById(12)).andReturn(exam(3)).anyTimes();
        EasyMock.expect(submissionDao.updateScore(EasyMock.eq(10), EasyMock.eq(1), EasyMock.anyObject(BigDecimal.class))).andReturn(1).anyTimes();
        EasyMock.expect(submissionDao.updateScore(EasyMock.eq(10), EasyMock.eq(2), EasyMock.anyObject(BigDecimal.class))).andReturn(0).anyTimes();
        EasyMock.expect(submissionDao.updateScore(EasyMock.eq(12), EasyMock.eq(3), EasyMock.anyObject(BigDecimal.class))).andReturn(1).anyTimes();
        EasyMock.replay(examDao, submissionDao);

        assertTrue(single("10", "1", "88.5").contains("成绩录入成功"));
        assertTrue(single("10", "2", "100").contains("没有提交记录"));
        assertTrue(single("12", "3", "0").contains("成绩录入成功"));
    }

    @Test
    public void testBatchValidationAndExamCheck() throws Exception {
        ScoreSaveServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/exam/saveScores", params("examId", "10"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("examId 与 scores 均不能为空"));

        EasyMock.expect(examDao.getById(10)).andReturn(exam(1)).anyTimes();
        EasyMock.replay(examDao);
        assertTrue(batch("10", "[]").contains("仅已结束的考试可以录入成绩"));
    }

    @Test
    public void testBatchNotArrayAndMixedResults() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(2)).anyTimes();
        EasyMock.replay(examDao);

        assertTrue(batch("10", "{\"a\":1}").contains("scores 必须是 JSON 数组"));

        EasyMock.reset(submissionDao);
        EasyMock.expect(submissionDao.updateScore(EasyMock.eq(10), EasyMock.eq(1), EasyMock.anyObject(BigDecimal.class))).andReturn(1).anyTimes();
        EasyMock.expect(submissionDao.updateScore(EasyMock.eq(10), EasyMock.eq(2), EasyMock.anyObject(BigDecimal.class))).andReturn(0).anyTimes();
        EasyMock.replay(submissionDao);
        String json = "[{\"studentId\":1,\"score\":88.5},{\"studentId\":2,\"score\":90},{\"score\":80},{\"studentId\":3,\"score\":120}]";
        String body = batch("10", json);
        assertTrue(body.contains("\"code\":200") && body.contains("\"total\":4")
                && body.contains("\"success\":1") && body.contains("studentId 缺失")
                && body.contains("成绩格式不正确") && body.contains("该学生本场没有提交记录"));
    }

    @Test
    public void testExceptionReturns500() throws Exception {
        EasyMock.expect(examDao.getById(10)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(examDao);
        String body = single("10", "1", "90");
        assertTrue(body.contains("\"code\":500"));
    }
}