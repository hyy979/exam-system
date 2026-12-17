package com.henu.exam.servlet;

import com.henu.exam.entity.Student;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.StudentService;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StudentServletTest {

    private final StudentService studentService = EasyMock.createNiceMock(StudentService.class);

    private StudentServlet servlet() {
        StudentServlet s = new StudentServlet();
        setField(s, "studentService", studentService);
        return s;
    }

    @Test
    public void testForbiddenForStudentAndNull() throws Exception {
        StudentServlet s = servlet();
        Exchange ex1 = exchange(null, "/exam-system/api/student");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":403"));

        Exchange ex2 = exchange(studentUser(1, "2023001", "张三"), "/exam-system/api/student");
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("无权限访问"));
    }

    @Test
    public void testListSuccess() throws Exception {
        Student st = new Student();
        st.setId(1);
        st.setStudentNo("2023001");
        st.setName("张三");
        EasyMock.expect(studentService.listStudents(10)).andReturn(Collections.singletonList(st)).anyTimes();
        EasyMock.replay(studentService);
        StudentServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/student", params("action", "list", "examId", "10"));
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200") && ex.body().contains("2023001"));
    }

    @Test
    public void testDeleteAndUnknownActionAndBadNumber() throws Exception {
        studentService.deleteStudent(5);
        EasyMock.expectLastCall().anyTimes();
        EasyMock.replay(studentService);
        StudentServlet s = servlet();

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/student", params("action", "delete", "id", "5"));
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":200") && ex1.body().contains("删除成功"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/student", params("action", "other"));
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":400"));

        Exchange ex3 = exchange(teacherUser(), "/exam-system/api/student", params("action", "list", "examId", "abc"));
        s.doGet(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":500"));
        EasyMock.verify(studentService);
    }

    @Test
    public void testPostUpdateAndAddSuccess() throws Exception {
        studentService.updateStudent(EasyMock.anyObject(Student.class));
        EasyMock.expectLastCall().anyTimes();
        studentService.addSingleStudent(EasyMock.anyObject(Student.class));
        EasyMock.expectLastCall().anyTimes();
        EasyMock.replay(studentService);
        StudentServlet s = servlet();

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/student",
                params("action", "update", "id", "3", "name", "新名", "className", "计科2班"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":200") && ex1.body().contains("修改成功"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/student",
                params("examId", "10", "studentNo", "2023002", "name", "李四", "className", "计科1班"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":200") && ex2.body().contains("添加成功"));
    }

    @Test
    public void testPostBusinessExceptionAndSystemException() throws Exception {
        studentService.updateStudent(EasyMock.anyObject(Student.class));
        EasyMock.expectLastCall().andThrow(new BusinessException("学号重复")).anyTimes();
        EasyMock.replay(studentService);
        StudentServlet s = servlet();
        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/student",
                params("action", "update", "id", "3", "name", "x"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":400") && ex1.body().contains("学号重复"));

        Exchange ex2 = exchange(teacherUser(), "/exam-system/api/student", params("action", "update", "id", "abc"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":500"));

        EasyMock.reset(studentService);
        studentService.addSingleStudent(EasyMock.anyObject(Student.class));
        EasyMock.expectLastCall().andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(studentService);
        Exchange ex3 = exchange(teacherUser(), "/exam-system/api/student",
                params("examId", "10", "studentNo", "2023003", "name", "王五"));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":500"));
    }
}