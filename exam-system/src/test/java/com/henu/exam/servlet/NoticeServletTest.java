package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.NoticeDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Notice;
import com.henu.exam.entity.User;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NoticeServletTest {

    private final NoticeDao noticeDao = EasyMock.createNiceMock(NoticeDao.class);
    private final ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);
    private final SystemConfigDao configDao = EasyMock.createNiceMock(SystemConfigDao.class);

    private NoticeServlet servlet() {
        NoticeServlet s = new NoticeServlet();
        setField(s, "noticeDao", noticeDao);
        setField(s, "examDao", examDao);
        setField(s, "systemConfigDao", configDao);
        return s;
    }

    private Exam exam(int id, int status) {
        Exam e = new Exam();
        e.setId(id);
        e.setName("考试");
        e.setStatus(status);
        return e;
    }

    private Notice notice(int id, int teacherId) {
        Notice n = new Notice();
        n.setId(id);
        n.setExamId(10);
        n.setTeacherId(teacherId);
        n.setContent("考试开始");
        n.setCreateTime(LocalDateTime.of(2026, 12, 17, 10, 0));
        n.setTeacherName("王老师");
        return n;
    }

    @Test
    public void testDoGetUnauthorizedAndBadUri() throws Exception {
        NoticeServlet s = servlet();
        Exchange ex1 = exchange(null, "/exam-system/api/notice/list", params("examId", "10"));
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":401"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/notice/other");
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":400"));
    }

    @Test
    public void testDoGetListValidationAndBadFormat() throws Exception {
        NoticeServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/notice/list");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("缺少考试ID参数"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/notice/list", params("examId", "abc"));
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("考试ID格式不正确"));

        Exchange ex3 = exchange(teacherUser(), "/exam-system/api/notice/list", params("examId", "10"));
        s.doGet(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":500"), "无 config mock 返回 500: " + ex3.body());
    }

    @Test
    public void testDoGetListForStudentNotEnteredAndEntered() throws Exception {
        EasyMock.expect(configDao.getInt("notice_keep_minutes", 120)).andReturn(120).anyTimes();
        EasyMock.expect(noticeDao.listValidByExamId(10, 120)).andReturn(Collections.singletonList(notice(1, 2))).anyTimes();
        EasyMock.replay(configDao, noticeDao);
        NoticeServlet s = servlet();
        User stu = studentUser(5, "2023001", "张三");

        Exchange ex1 = exchange(stu, "/exam-system/api/notice/list", params("examId", "10"));
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("请先进入该场考试"));

        Map<String, Object> attrs = new HashMap<>();
        attrs.put("examId", 10);
        Exchange ex2 = exchange(stu, "/exam-system/api/notice/list", params("examId", "10"), attrs);
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":200") && ex2.body().contains("王老师")
                && ex2.body().contains("考试开始"));
    }

    @Test
    public void testDoGetListSuccessForTeacherAndException() throws Exception {
        EasyMock.expect(configDao.getInt("notice_keep_minutes", 120)).andReturn(120).anyTimes();
        EasyMock.expect(noticeDao.listValidByExamId(10, 120)).andReturn(Collections.singletonList(notice(1, 2))).anyTimes();
        EasyMock.replay(configDao, noticeDao);
        NoticeServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/notice/list", params("examId", "10"));
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200"));

        EasyMock.reset(configDao);
        EasyMock.expect(configDao.getInt(EasyMock.anyObject(), EasyMock.anyInt())).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(configDao);
        Exchange ex500 = exchange(teacherUser(), "/exam-system/api/notice/list", params("examId", "10"));
        s.doGet(ex500.req, ex500.resp);
        assertTrue(ex500.body().contains("\"code\":500"));
    }

    @Test
    public void testDoPostUnauthorizedAndForbiddenAndUnknown() throws Exception {
        NoticeServlet s = servlet();
        Exchange ex1 = exchange(null, "/exam-system/api/notice/add");
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":401"));

        Exchange ex2 = exchange(studentUser(5, "2023001", "张三"), "/exam-system/api/notice/add");
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":403"));

        Exchange ex3 = exchange(adminUser(), "/exam-system/api/notice/other");
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":400"));
    }

    @Test
    public void testAddValidation() throws Exception {
        NoticeServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/notice/add", params("content", "x"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("缺少考试ID参数"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "10"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("通知内容不能为空"));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 501; i++) sb.append('a');
        Exchange ex3 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "10", "content", sb.toString()));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("不能超过500字"));

        Exchange ex4 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "abc", "content", "hi"));
        s.doPost(ex4.req, ex4.resp);
        assertTrue(ex4.body().contains("考试ID格式不正确"));
    }

    @Test
    public void testAddExamMissingAndNotOngoing() throws Exception {
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(examDao.getById(11)).andReturn(exam(11, 2)).anyTimes();
        EasyMock.replay(examDao);
        NoticeServlet s = servlet();

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "99", "content", "hi"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("考试不存在"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "11", "content", "hi"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("仅进行中的考试可发布通知"));
    }

    @Test
    public void testAddTeacherIdNullAndSuccess() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(noticeDao.insert(10, 2, "请注意")).andReturn(1).anyTimes();
        EasyMock.replay(examDao, noticeDao);
        NoticeServlet s = servlet();

        User noId = teacherUser();
        noId.setId(null);
        Exchange ex0 = exchange(noId, "/exam-system/api/notice/add", params("examId", "10", "content", "hi"));
        s.doPost(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("登录信息异常"));

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "10", "content", "请注意"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":200") && ex1.body().contains("发布成功"));
    }

    @Test
    public void testDeleteValidationAndPermissions() throws Exception {
        EasyMock.expect(noticeDao.getById(1)).andReturn(notice(1, 2)).anyTimes();
        EasyMock.expect(noticeDao.getById(2)).andReturn(notice(2, 9)).anyTimes();
        EasyMock.expect(noticeDao.deleteById(1)).andReturn(1).anyTimes();
        EasyMock.expect(noticeDao.deleteById(2)).andReturn(1).anyTimes();
        EasyMock.expect(noticeDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.replay(noticeDao);
        NoticeServlet s = servlet();

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/notice/delete");
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("缺少通知ID参数"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/notice/delete", params("id", "x"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("通知ID格式不正确"));

        Exchange ex3 = exchange(teacherUser(), "/exam-system/api/notice/delete", params("id", "99"));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("通知不存在"));

        Exchange ex4 = exchange(teacherUser(), "/exam-system/api/notice/delete", params("id", "2"));
        s.doPost(ex4.req, ex4.resp);
        assertTrue(ex4.body().contains("仅发布者本人或管理员可删除"));

        Exchange ex5 = exchange(teacherUser(), "/exam-system/api/notice/delete", params("id", "1"));
        s.doPost(ex5.req, ex5.resp);
        assertTrue(ex5.body().contains("\"code\":200") && ex5.body().contains("删除成功"));

        Exchange ex6 = exchange(adminUser(), "/exam-system/api/notice/delete", params("id", "2"));
        s.doPost(ex6.req, ex6.resp);
        assertTrue(ex6.body().contains("\"code\":200"));
    }

    @Test
    public void testAddExceptionReturns500() throws Exception {
        EasyMock.expect(examDao.getById(10)).andReturn(exam(10, 1)).anyTimes();
        EasyMock.expect(noticeDao.insert(10, 2, "hi")).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(examDao, noticeDao);
        NoticeServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/notice/add", params("examId", "10", "content", "hi"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":500"));
    }
}