package com.henu.exam.servlet;

import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.User;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ConfigServletTest {

    private final SystemConfigDao configDao = EasyMock.createNiceMock(SystemConfigDao.class);

    private ConfigServlet servlet() {
        ConfigServlet s = new ConfigServlet();
        setField(s, "configDao", configDao);
        return s;
    }

    private Map<String, String> existing() {
        Map<String, String> m = new HashMap<>();
        m.put("allow_teacher_clean", "1");
        m.put("page_size", "10");
        m.put("timer_interval", "60");
        return m;
    }

    private ServletInputStream sjis(String body) throws Exception {
        ByteArrayInputStream bais = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
        return new ServletInputStream() {
            @Override public boolean isFinished() { return bais.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(ReadListener readListener) { }
            @Override public int read() { return bais.read(); }
        };
    }

    private String post(User user, String body) throws Exception {
        ConfigServlet s = servlet();
        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = EasyMock.createNiceMock(HttpSession.class);
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();
        if (user != null) {
            EasyMock.expect(req.getSession(false)).andReturn(session).anyTimes();
            EasyMock.expect(session.getAttribute("loginUser")).andReturn(user).anyTimes();
        } else {
            EasyMock.expect(req.getSession(false)).andReturn(null).anyTimes();
        }
        EasyMock.expect(req.getInputStream()).andReturn(sjis(body)).anyTimes();
        EasyMock.replay(req, resp, session);
        s.doPost(req, resp);
        pw.flush();
        return sw.toString();
    }

    @Test
    public void testDoGetForbiddenSuccessAndException() throws Exception {
        ConfigServlet s = servlet();
        Exchange ex0 = exchange(null, "/exam-system/api/config");
        s.doGet(ex0.req, ex0.resp);
        assertTrue(ex0.body().contains("\"code\":403"));

        Exchange ex1 = exchange(teacherUser(), "/exam-system/api/config");
        s.doGet(ex1.req, ex1.resp);
        assertTrue(ex1.body().contains("仅管理员可访问"));

        EasyMock.expect(configDao.listAllWithDescription()).andReturn(Collections.emptyList()).anyTimes();
        EasyMock.replay(configDao);
        Exchange ex2 = exchange(adminUser(), "/exam-system/api/config");
        s.doGet(ex2.req, ex2.resp);
        assertTrue(ex2.body().contains("\"code\":200") && ex2.body().contains("查询成功"));

        EasyMock.reset(configDao);
        EasyMock.expect(configDao.listAllWithDescription()).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(configDao);
        Exchange ex3 = exchange(adminUser(), "/exam-system/api/config");
        s.doGet(ex3.req, ex3.resp);
        assertTrue(ex3.body().contains("\"code\":500"));
    }

    @Test
    public void testPostForbiddenEmptyAndMalformed() throws Exception {
        ConfigServlet s = servlet();
        Exchange ex = exchange(teacherUser(), "/exam-system/api/config");
        s.doPost(ex.req, ex.resp);
        assertTrue(ex.body().contains("\"code\":403"));

        assertTrue(post(adminUser(), "{}").contains("提交的配置为空"));
        assertTrue(post(adminUser(), "not-json").contains("\"code\":500"));
    }

    @Test
    public void testPostUnknownKeyAndValidationErrors() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.replay(configDao);

        assertTrue(post(adminUser(), "{\"unknown\":\"1\"}").contains("未知配置项"));
        assertTrue(post(adminUser(), "{\"allow_teacher_clean\":\"2\"}").contains("只能为 0 或 1"));
        assertTrue(post(adminUser(), "{\"page_size\":\"abc\"}").contains("必须为整数"));
        assertTrue(post(adminUser(), "{\"page_size\":\"-1\"}").contains("不能为负数"));
        assertTrue(post(adminUser(), "{\"timer_interval\":\"5\"}").contains("不能小于 10 秒"));
    }

    @Test
    public void testPostSuccessCountsUpdatedOnlyPositive() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.expect(configDao.update("allow_teacher_clean", "0")).andReturn(1).anyTimes();
        EasyMock.expect(configDao.update("page_size", "20")).andReturn(0).anyTimes();
        EasyMock.expect(configDao.update("timer_interval", "60")).andReturn(1).anyTimes();
        EasyMock.replay(configDao);

        String body = post(adminUser(), "{\"allow_teacher_clean\":\" 0 \",\"page_size\":\"20\",\"timer_interval\":\"60\"}");
        assertTrue(body.contains("\"code\":200") && body.contains("保存成功") && body.contains("\"updated\":2"));
    }

    @Test
    public void testPostDaoExceptionReturns500() throws Exception {
        EasyMock.expect(configDao.getAll()).andThrow(new RuntimeException("db")).anyTimes();
        EasyMock.replay(configDao);
        assertTrue(post(adminUser(), "{\"page_size\":\"20\"}").contains("\"code\":500"));
    }
}