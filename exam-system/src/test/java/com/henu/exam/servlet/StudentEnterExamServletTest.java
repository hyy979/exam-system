package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.User;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StudentEnterExamServletTest {

    private final ExamDao examDao = EasyMock.createNiceMock(ExamDao.class);
    private final StudentDao studentDao = EasyMock.createNiceMock(StudentDao.class);
    private final LoginBindDao bindDao = EasyMock.createNiceMock(LoginBindDao.class);
    private static final String STU_NO = "2023001";
    private static final int EXAM_ID = 10;

    private StudentEnterExamServlet servlet() {
        StudentEnterExamServlet s = new StudentEnterExamServlet();
        setField(s, "examDao", examDao);
        setField(s, "studentDao", studentDao);
        setField(s, "loginBindDao", bindDao);
        return s;
    }

    private Map<String, Object> stuSession() {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("stuNo", STU_NO);
        return attrs;
    }

    private User stu() {
        return studentUser(5, STU_NO, "张三");
    }

    private Exam exam(Integer status) {
        Exam e = new Exam();
        e.setId(EXAM_ID);
        e.setStatus(status);
        return e;
    }

    private Student student() {
        Student s = new Student();
        s.setId(77);
        s.setExamId(EXAM_ID);
        s.setStudentNo(STU_NO);
        s.setName("张三");
        return s;
    }

    private String enter(String examId, User user, Map<String, Object> attrs) throws Exception {
        StudentEnterExamServlet s = servlet();
        Exchange ex = exchange(user, "/exam-system/api/student/enterExam", params("examId", examId), attrs);
        s.doPost(ex.req, ex.resp);
        return ex.body();
    }

    @Test
    public void testUnauthorizedAndMissingSessionValues() throws Exception {
        assertTrue(enter("10", null, new HashMap<>()).contains("未登录，请先登录"));
        assertTrue(enter("10", teacherUser(), new HashMap<>()).contains("未登录，请先登录"));
        assertTrue(enter("10", stu(), new HashMap<>()).contains("登录信息已失效"));
        assertTrue(enter(null, stu(), stuSession()).contains("缺少考试ID参数"));
        assertTrue(enter("abc", stu(), stuSession()).contains("考试ID格式不正确"));
    }

    @Test
    public void testExamStatusAndNotInList() throws Exception {
        EasyMock.expect(examDao.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(examDao.getById(10)).andReturn(exam(0)).anyTimes();
        EasyMock.expect(examDao.getById(11)).andReturn(exam(2)).anyTimes();
        EasyMock.expect(examDao.getById(12)).andReturn(exam(3)).anyTimes();
        EasyMock.expect(examDao.getById(13)).andReturn(exam(1)).anyTimes();
        EasyMock.expect(studentDao.findByExamIdAndNo(13, STU_NO)).andReturn(null).anyTimes();
        EasyMock.replay(examDao, studentDao);

        assertTrue(enter("99", stu(), stuSession()).contains("考试不存在"));
        assertTrue(enter("10", stu(), stuSession()).contains("考试尚未开始"));
        assertTrue(enter("11", stu(), stuSession()).contains("考试已结束"));
        assertTrue(enter("12", stu(), stuSession()).contains("考试已结束"));
        assertTrue(enter("13", stu(), stuSession()).contains("你不在本场考试名单中"));
    }

    @Test
    public void testSameIpRebindRefreshesTime() throws Exception {
        EasyMock.expect(examDao.getById(EXAM_ID)).andReturn(exam(1)).anyTimes();
        EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STU_NO)).andReturn(student()).anyTimes();
        LoginBind bound = new LoginBind();
        bound.setId(3);
        bound.setIpAddress("127.0.0.1");
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(bound).anyTimes();
        EasyMock.expect(bindDao.updateLoginTime(3)).andReturn(1).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao);
        String body = enter("10", stu(), stuSession());
        assertTrue(body.contains("\"code\":200") && body.contains("进入考试成功"));
    }

    @Test
    public void testOtherMachineBoundRejected() throws Exception {
        EasyMock.expect(examDao.getById(EXAM_ID)).andReturn(exam(1)).anyTimes();
        EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STU_NO)).andReturn(student()).anyTimes();
        LoginBind bound = new LoginBind();
        bound.setId(3);
        bound.setIpAddress("10.0.0.99");
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(bound).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao);
        assertTrue(enter("10", stu(), stuSession()).contains("已在其他计算机登录"));
    }

    @Test
    public void testMachineOccupiedAndFreshBindSuccess() throws Exception {
        EasyMock.expect(examDao.getById(EXAM_ID)).andReturn(exam(1)).anyTimes();
        EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STU_NO)).andReturn(student()).anyTimes();
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(null).anyTimes();
        LoginBind occupied = new LoginBind();
        occupied.setStudentId(88);
        EasyMock.expect(bindDao.findByExamAndIp(EXAM_ID, "127.0.0.1")).andReturn(occupied).anyTimes();
        EasyMock.replay(examDao, studentDao, bindDao);
        assertTrue(enter("10", stu(), stuSession()).contains("本机已被其他学生登录"));

        EasyMock.reset(bindDao);
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.findByExamAndIp(EXAM_ID, "127.0.0.1")).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.insert(EXAM_ID, 77, "127.0.0.1")).andReturn(1).anyTimes();
        EasyMock.replay(bindDao);
        String body = enter("10", stu(), stuSession());
        assertTrue(body.contains("\"code\":200") && body.contains("\"studentNo\":\"2023001\""));
    }

    @Test
    public void testConflictMessagesAndOtherSqlException() throws Exception {
        EasyMock.expect(examDao.getById(EXAM_ID)).andReturn(exam(1)).anyTimes();
        EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STU_NO)).andReturn(student()).anyTimes();
        EasyMock.replay(examDao, studentDao);
        EasyMock.reset(bindDao);
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.findByExamAndIp(EXAM_ID, "127.0.0.1")).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.insert(EXAM_ID, 77, "127.0.0.1")).andThrow(new SQLException("Duplicate entry uk_exam_student")).anyTimes();
        EasyMock.replay(bindDao);
        assertTrue(enter("10", stu(), stuSession()).contains("已在其他计算机登录"));

        EasyMock.reset(bindDao);
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.findByExamAndIp(EXAM_ID, "127.0.0.1")).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.insert(EXAM_ID, 77, "127.0.0.1")).andThrow(new SQLException("Duplicate entry uk_exam_ip")).anyTimes();
        EasyMock.replay(bindDao);
        assertTrue(enter("10", stu(), stuSession()).contains("本机已被其他学生登录"));

        EasyMock.reset(bindDao);
        EasyMock.expect(bindDao.findByExamAndStudent(EXAM_ID, 77)).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.findByExamAndIp(EXAM_ID, "127.0.0.1")).andReturn(null).anyTimes();
        EasyMock.expect(bindDao.insert(EXAM_ID, 77, "127.0.0.1")).andThrow(new SQLException("connection lost")).anyTimes();
        EasyMock.replay(bindDao);
        assertTrue(enter("10", stu(), stuSession()).contains("\"code\":500"));
    }

    @Test
    public void testSkipIpBindPropertyAllowsWithoutDaoCalls() throws Exception {
        System.setProperty("exam.perf.skipIpBind", "true");
        try {
            EasyMock.expect(examDao.getById(EXAM_ID)).andReturn(exam(1)).anyTimes();
            EasyMock.expect(studentDao.findByExamIdAndNo(EXAM_ID, STU_NO)).andReturn(student()).anyTimes();
            EasyMock.replay(examDao, studentDao, bindDao);
            String body = enter("10", stu(), stuSession());
            assertTrue(body.contains("\"code\":200") && body.contains("进入考试成功"));
            EasyMock.verify(bindDao);
        } finally {
            System.clearProperty("exam.perf.skipIpBind");
        }
    }

    @Test
    public void testDaoExceptionReturns500() throws Exception {
        EasyMock.expect(examDao.getById(EXAM_ID)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(examDao);
        assertTrue(enter("10", stu(), stuSession()).contains("\"code\":500"));
    }
}