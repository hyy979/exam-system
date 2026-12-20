package com.henu.exam.servlet;

import com.henu.exam.dao.UserDao;
import com.henu.exam.entity.User;
import com.henu.exam.util.MD5Util;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LoginServletTest {

    private String runLogin(String username, String password, UserDao userDao) throws Exception {
        LoginServlet servlet = new LoginServlet();
        Field f = LoginServlet.class.getDeclaredField("userDao");
        f.setAccessible(true);
        f.set(servlet, userDao);

        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = EasyMock.createNiceMock(HttpSession.class);

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);

        EasyMock.expect(req.getParameter("username")).andReturn(username).anyTimes();
        EasyMock.expect(req.getParameter("password")).andReturn(password).anyTimes();
        EasyMock.expect(req.getSession()).andReturn(session).anyTimes();
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();

        EasyMock.replay(req, resp, session);

        servlet.doPost(req, resp);
        pw.flush();
        return sw.toString();
    }

    @Test
    public void testLoginUsernameNotExists() throws Exception {
        UserDao mockDao = EasyMock.createMock(UserDao.class);
        EasyMock.expect(mockDao.getByUsername("nobody")).andReturn(null);
        EasyMock.replay(mockDao);

        String json = runLogin("nobody", "123456", mockDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("用户名或密码错误"));
        EasyMock.verify(mockDao);
    }

    @Test
    public void testLoginWrongPassword() throws Exception {
        User user = new User();
        user.setUsername("admin");
        user.setPassword(MD5Util.encrypt("admin"));
        user.setName("系统管理员");
        user.setRole(1);
        user.setIsAdmin(1);

        UserDao mockDao = EasyMock.createMock(UserDao.class);
        EasyMock.expect(mockDao.getByUsername("admin")).andReturn(user);
        EasyMock.replay(mockDao);

        String json = runLogin("admin", "wrong", mockDao);
        assertTrue(json.contains("\"code\":400"));
        assertTrue(json.contains("用户名或密码错误"));
        EasyMock.verify(mockDao);
    }

    @Test
    public void testLoginSuccess() throws Exception {
        User user = new User();
        user.setUsername("admin");
        user.setPassword(MD5Util.encrypt("admin"));
        user.setName("系统管理员");
        user.setRole(1);
        user.setIsAdmin(1);

        UserDao mockDao = EasyMock.createMock(UserDao.class);
        EasyMock.expect(mockDao.getByUsername("admin")).andReturn(user);
        EasyMock.replay(mockDao);

        String json = runLogin("admin", "admin", mockDao);
        assertTrue(json.contains("\"code\":200"));
        assertTrue(json.contains("登录成功"));
        EasyMock.verify(mockDao);
    }

    @Test
    public void testLoginDaoException() throws Exception {
        UserDao mockDao = EasyMock.createMock(UserDao.class);
        EasyMock.expect(mockDao.getByUsername("admin")).andThrow(new SQLException("db error"));
        EasyMock.replay(mockDao);

        String json = runLogin("admin", "admin", mockDao);
        assertTrue(json.contains("\"code\":500"));
        assertTrue(json.contains("系统繁忙"));
        EasyMock.verify(mockDao);
    }
}