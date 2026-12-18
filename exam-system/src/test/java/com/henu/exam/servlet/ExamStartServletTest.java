package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.sql.SQLException;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class ExamStartServletTest {

    private String runStart(String id, ExamDao examDao, SystemConfigDao configDao) throws Exception {
        ExamStartServlet servlet = new ExamStartServlet();

        Field f1 = ExamStartServlet.class.getDeclaredField("examDao");
        f1.setAccessible(true);
        f1.set(servlet, examDao);

        Field f2 = ExamStartServlet.class.getDeclaredField("systemConfigDao");
        f2.setAccessible(true);
        f2.set(servlet, configDao);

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
    public void testStartEmptyId() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);
        EasyMock.replay(examDao, configDao);

        String json = runStart("", examDao, configDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试ID不能为空"));
    }

    @Test
    public void testStartExamNotFound() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(null);
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("考试不存在"));
        EasyMock.verify(examDao);
    }

    @Test
    public void testStartStatusNotZero() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(1);

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);
        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("仅未开始的考试可开启"));
    }

    @Test
    public void testStartAnotherRunning() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(0);
        exam.setStartTime(LocalDateTime.now());

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);

        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.expect(examDao.getCurrentRunning()).andReturn(new Exam());
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("当前已有考试进行中"));
    }

    @Test
    public void testStartOutOfTimeRange() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(0);
        exam.setStartTime(LocalDateTime.now().plusMinutes(60));

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);

        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.expect(examDao.getCurrentRunning()).andReturn(null);
        EasyMock.expect(configDao.getInt("manual_open_threshold", 15)).andReturn(15);
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("不在允许开启时间范围内"));
    }

    @Test
    public void testStartSuccess() throws Exception {
        Exam exam = new Exam();
        exam.setId(1);
        exam.setStatus(0);
        exam.setStartTime(LocalDateTime.now());

        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);

        EasyMock.expect(examDao.getById(1)).andReturn(exam);
        EasyMock.expect(examDao.getCurrentRunning()).andReturn(null);
        EasyMock.expect(configDao.getInt("manual_open_threshold", 15)).andReturn(15);
        EasyMock.expect(examDao.startExam(1)).andReturn(1);
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("考试已开启"));
        EasyMock.verify(examDao, configDao);
    }

    @Test
    public void testStartDaoException() throws Exception {
        ExamDao examDao = EasyMock.createMock(ExamDao.class);
        SystemConfigDao configDao = EasyMock.createMock(SystemConfigDao.class);

        EasyMock.expect(examDao.getById(1)).andThrow(new SQLException("db error"));
        EasyMock.replay(examDao, configDao);

        String json = runStart("1", examDao, configDao);
        assertTrue(json.contains("\"code\":500"));
        assertTrue(json.contains("系统繁忙"));
    }
}