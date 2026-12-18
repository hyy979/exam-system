package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExamEndServletTest {

    private String runEnd(String id, ExamDao examDao) throws Exception {
        ExamEndServlet servlet = new ExamEndServlet();

        Field f = ExamEndServlet.class.getDeclaredField("examDao");
        f.setAccessible(true);
        f.set(servlet, examDao);

        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);

        EasyMock.expect(req.getParameter("id")).andReturn(id).anyTimes();
        EasyMock.expect(req.getSession(false)).andReturn(null).anyTimes();
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();

        EasyMock.replay(req, resp);

        servlet.doPost(req, resp);
        pw.flush();
        return sw.toString();
    }

    @Test
    public void testEndEmptyId() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.replay(examDao);

        String json = runEnd("", examDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试ID不能为空"));
    }

    @Test
    public void testEndExamNotFound() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(null);
        EasyMock.replay(examDao);

        String json = runEnd("1", examDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试不存在"));
    }

    @Test
    public void testEndStatusNotRunning() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(0);

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.replay(examDao);

        String json = runEnd("1", examDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("仅进行中的考试可结束"));
    }

    @Test
    public void testEndSuccess() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(1);

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.expect(examDao.endExam(1)).andReturn(1);
        EasyMock.replay(examDao);

        String json = runEnd("1", examDao);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("考试已结束"));
    }

    @Test
    public void testEndRowsZero() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(1);

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.expect(examDao.endExam(1)).andReturn(0);
        EasyMock.replay(examDao);

        String json = runEnd("1", examDao);
        assertTrue(json.contains("\"code\":500"));
        assertTrue(json.contains("结束失败"));
    }

    @Test
    public void testEndDaoException() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        EasyMock.expect(examDao.getById(1)).andThrow(new SQLException("db error"));
        EasyMock.replay(examDao);

        String json = runEnd("1", examDao);
        assertTrue(json.contains("\"code\":500"));
        assertTrue(json.contains("系统繁忙"));
    }
}