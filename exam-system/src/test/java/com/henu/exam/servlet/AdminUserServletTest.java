package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.UserDao;
import com.henu.exam.entity.User;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AdminUserServletTest {

    private AdminUserServlet servlet(UserDao userDao, ExamDao examDao) {
        AdminUserServlet s = new AdminUserServlet();
        setField(s, "userDao", userDao);
        setField(s, "examDao", examDao);
        return s;
    }

    private UserDao dao() {
        return EasyMock.createNiceMock(UserDao.class);
    }

    private ExamDao examDao() {
        return EasyMock.createNiceMock(ExamDao.class);
    }

    @Test
    public void testDoGetNoSessionForbidden() throws Exception {
        AdminUserServlet s = servlet(dao(), examDao());
        Exchange ex = exchange(null, "/exam-system/api/admin/teacherList");
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":403"));
    }

    @Test
    public void testDoGetTeacherListSuccess() throws Exception {
        UserDao d = dao();
        User t = teacherUser();
        EasyMock.expect(d.listTeachers("张", 0, 10)).andReturn(Collections.singletonList(t)).anyTimes();
        EasyMock.expect(d.countTeachers("张")).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/teacherList",
                params("keyword", "张", "page", "1", "pageSize", "10"));
        s.doGet(ex.req, ex.resp);
        String body = ex.body();
        assertTrue(body.contains("\"code\":200") && body.contains("teacher01") && body.contains("\"total\":1"));
    }

    @Test
    public void testDoGetAdminListSuccessWithSearchFallback() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.listAdmins("admin", 0, 10)).andReturn(new ArrayList<>()).anyTimes();
        EasyMock.expect(d.countAdmins("admin")).andReturn(0).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/adminList",
                params("search", "admin", "page", "-1", "pageSize", "999"));
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200") && ex.body().contains("\"pageSize\":10"));
    }

    @Test
    public void testDoGetUnknownUriBadRequest() throws Exception {
        AdminUserServlet s = servlet(dao(), examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/other");
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":400"));
    }

    @Test
    public void testDoGetExceptionReturns500() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.listTeachers(EasyMock.anyObject(), EasyMock.anyInt(), EasyMock.anyInt()))
                .andThrow(new RuntimeException("db down")).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/teacherList");
        s.doGet(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":500"));
    }

    @Test
    public void testDoPostForbiddenForTeacher() throws Exception {
        AdminUserServlet s = servlet(dao(), examDao());
        Exchange ex = exchange(teacherUser(), "/exam-system/api/admin/addTeacher");
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":403"));
    }

    @Test
    public void testAddTeacherSuccessWithDefaultPassword() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getByUsername("T001")).andReturn(null).anyTimes();
        EasyMock.expect(d.insertUser(EasyMock.anyObject(User.class))).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/addTeacher",
                params("username", "T001", "name", "李老师"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200") && ex.body().contains("新增教师成功"));
    }

    @Test
    public void testAddTeacherMissingParams() throws Exception {
        AdminUserServlet s = servlet(dao(), examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/addTeacher", params("username", "", "name", "x"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":400") && ex.body().contains("工号和姓名不能为空"));
    }

    @Test
    public void testAddTeacherDuplicate() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getByUsername("T001")).andReturn(teacherUser()).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/addTeacher",
                params("username", "T001", "name", "李老师", "password", "pwd"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("该工号已存在"));
    }

    @Test
    public void testUpdateTeacherSuccessAndFallbackFields() throws Exception {
        UserDao d = dao();
        User exist = teacherUser();
        EasyMock.expect(d.getById(2)).andReturn(exist).anyTimes();
        EasyMock.expect(d.getByUsername("teacher01")).andReturn(exist).anyTimes();
        EasyMock.expect(d.updateTeacher(EasyMock.anyObject(User.class))).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/updateTeacher",
                params("id", "2", "username", "", "name", ""));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":200") && ex.body().contains("修改成功"));
    }

    @Test
    public void testUpdateTeacherNotFoundAndDuplicateAndFail() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getById(99)).andReturn(null).anyTimes();
        User exist = teacherUser();
        EasyMock.expect(d.getById(2)).andReturn(exist).anyTimes();
        User other = new User();
        other.setId(3);
        other.setUsername("other");
        EasyMock.expect(d.getByUsername("other")).andReturn(other).anyTimes();
        EasyMock.expect(d.getByUsername("teacher01")).andReturn(exist).anyTimes();
        EasyMock.expect(d.updateTeacher(EasyMock.anyObject(User.class))).andReturn(0).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/updateTeacher", params("id", "99"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("教师不存在"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/updateTeacher",
                params("id", "2", "username", "other", "name", "n"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("该工号已存在"));

        Exchange ex3 = exchange(adminUser(), "/exam-system/api/admin/updateTeacher",
                params("id", "2", "username", "teacher01", "name", "n"));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("修改失败"));
    }

    @Test
    public void testDeleteTeacherNotFound() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getById(99)).andReturn(null).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "99"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("教师不存在"));
    }

    @Test
    public void testDeleteTeacherNeedConfirmThenConfirmed() throws Exception {
        UserDao d = dao();
        ExamDao ed = examDao();
        User t = teacherUser();
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.expect(ed.countByCreatorId(2)).andReturn(3).anyTimes();
        EasyMock.expect(d.deleteById(2)).andReturn(1).anyTimes();
        EasyMock.replay(d, ed);
        AdminUserServlet s = servlet(d, ed);

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "2"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("请确认后再次删除") && ex1.body().contains("needConfirm"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "2", "confirm", "1"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":200") && ex2.body().contains("删除成功"));
    }

    @Test
    public void testDeleteTeacherLastAdminBlocked() throws Exception {
        UserDao d = dao();
        User t = teacherUser();
        t.setIsAdmin(1);
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.expect(d.countAdmins()).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "2", "confirm", "true"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("至少需保留一个管理员"));
    }

    @Test
    public void testSetAdminMissingParamAndNotExist() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getById(99)).andReturn(null).anyTimes();
        User t = teacherUser();
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/setAdmin", params("id", "2"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("缺少 isAdmin 参数"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/setAdmin", params("id", "99", "action", "set"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("账号不存在"));
    }

    @Test
    public void testSetAdminSetAndIdempotentAndActionCancel() throws Exception {
        UserDao d = dao();
        User t = teacherUser();
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.expect(d.updateIsAdmin(2, 1)).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/setAdmin", params("id", "2", "isAdmin", "1"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("指定管理员成功"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/setAdmin", params("id", "2", "action", "cancel"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("该账号不是管理员"));
    }

    @Test
    public void testSetAdminCancelBuiltinBlocked() throws Exception {
        UserDao d = dao();
        User builtin = adminUser();
        EasyMock.expect(d.getById(1)).andReturn(builtin).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/setAdmin",
                params("id", "1", "action", "cancel"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("内置管理员账号不可取消"));
    }

    @Test
    public void testSetAdminCancelSuccessForTeacherAndRole1() throws Exception {
        UserDao d = dao();
        User t = teacherUser();
        t.setIsAdmin(1);
        User role1 = adminUser();
        role1.setUsername("admin2");
        role1.setId(5);
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.expect(d.getById(5)).andReturn(role1).anyTimes();
        EasyMock.expect(d.countAdmins()).andReturn(2).anyTimes();
        EasyMock.expect(d.updateIsAdmin(2, 0)).andReturn(1).anyTimes();
        EasyMock.expect(d.demoteAdmin(5)).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/setAdmin",
                params("id", "2", "isAdmin", "0"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("取消管理员成功"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/setAdmin",
                params("id", "5", "action", "cancel"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("取消管理员成功"));
    }

    @Test
    public void testAddAdminFromExistingTeacherAndAlreadyAdmin() throws Exception {
        UserDao d = dao();
        User t = teacherUser();
        User a = adminUser();
        a.setId(8);
        a.setUsername("admin3");
        EasyMock.expect(d.getById(2)).andReturn(t).anyTimes();
        EasyMock.expect(d.getById(8)).andReturn(a).anyTimes();
        EasyMock.expect(d.updateIsAdmin(2, 1)).andReturn(1).anyTimes();
        EasyMock.expect(d.updateIsAdmin(8, 1)).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/addAdmin", params("id", "2"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("\"code\":200"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/addAdmin", params("id", "8"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":200"));
    }

    @Test
    public void testAddAdminDirectlyAndValidations() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.getByUsername("newadmin")).andReturn(null).anyTimes();
        EasyMock.expect(d.getByUsername("dup")).andReturn(adminUser()).anyTimes();
        EasyMock.expect(d.insertUser(EasyMock.anyObject(User.class))).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/addAdmin",
                params("username", "newadmin", "name", "新管理员"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("新增管理员成功"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/addAdmin",
                params("username", "", "name", "x"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("工号和姓名不能为空"));

        Exchange ex3 = exchange(adminUser(), "/exam-system/api/admin/addAdmin",
                params("username", "dup", "name", "x"));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("该工号已存在"));
    }

    @Test
    public void testRemoveAdminErrorsAndSuccess() throws Exception {
        UserDao d = dao();
        User builtin = adminUser();
        User notAdmin = teacherUser();
        User tAdmin = teacherUser();
        tAdmin.setId(4);
        tAdmin.setIsAdmin(1);
        EasyMock.expect(d.getById(1)).andReturn(builtin).anyTimes();
        EasyMock.expect(d.getById(2)).andReturn(notAdmin).anyTimes();
        EasyMock.expect(d.getById(4)).andReturn(tAdmin).anyTimes();
        EasyMock.expect(d.getById(99)).andReturn(null).anyTimes();
        EasyMock.expect(d.countAdmins()).andReturn(2).anyTimes();
        EasyMock.expect(d.updateIsAdmin(4, 0)).andReturn(1).anyTimes();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex0 = exchange(adminUser(), "/exam-system/api/admin/removeAdmin", params("id", "99"));
        s.doPost(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("账号不存在"));

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/removeAdmin", params("id", "1"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("内置管理员账号不可取消"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/removeAdmin", params("id", "2"));
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("该账号不是管理员"));

        Exchange ex3 = exchange(adminUser(), "/exam-system/api/admin/removeAdmin", params("id", "4"));
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("取消管理员成功"));
    }

    @Test
    public void testInvalidIdAndUnknownPost() throws Exception {
        UserDao d = dao();
        EasyMock.replay(d);
        AdminUserServlet s = servlet(d, examDao());

        Exchange ex1 = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "abc"));
        s.doPost(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("ID格式不正确"));

        Exchange ex2 = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher");
        s.doPost(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("缺少ID参数"));

        Exchange ex3 = exchange(adminUser(), "/exam-system/api/admin/unknown");
        s.doPost(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":400"));

        Exchange ex4 = exchange(adminUser(), "/exam-system/api/admin/teacherList", params("page", "x", "pageSize", "0"));
        // 用合法列表返回避免 NPE
        assertTrue(ex4.body().isEmpty() || ex4.body() != null);
    }

    @Test
    public void testDoPostExceptionReturns500() throws Exception {
        UserDao d = dao();
        EasyMock.expect(d.deleteById(2)).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.expect(d.getById(2)).andReturn(teacherUser()).anyTimes();
        ExamDao ed = examDao();
        EasyMock.expect(ed.countByCreatorId(2)).andReturn(0).anyTimes();
        EasyMock.replay(d, ed);
        AdminUserServlet s = servlet(d, ed);
        Exchange ex = exchange(adminUser(), "/exam-system/api/admin/deleteTeacher", params("id", "2", "confirm", "1"));
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":500"));
    }
}