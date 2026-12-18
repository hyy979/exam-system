package com.henu.exam.servlet;

import com.henu.exam.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.easymock.EasyMock;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * Servlet 单元测试公共辅助：用 EasyMock niceMock 构造请求/响应/session，
 * 简化参数设置、JSON 输出读取和私有字段注入。
 */
public class ServletTestSupport {

    public static class Exchange {
        public final HttpServletRequest req;
        public final HttpServletResponse resp;
        public final HttpSession session;
        public final StringWriter sw;
        public final PrintWriter pw;

        Exchange(HttpServletRequest req, HttpServletResponse resp, HttpSession session,
                 StringWriter sw, PrintWriter pw) {
            this.req = req;
            this.resp = resp;
            this.session = session;
            this.sw = sw;
            this.pw = pw;
        }

        public String body() {
            pw.flush();
            return sw.toString();
        }
    }

    public static Exchange exchange(User loginUser, String uri, Map<String, String> params) throws Exception {
        return exchange(loginUser, uri, params, new HashMap<>());
    }

    public static Exchange exchange(User loginUser, String uri, Map<String, String> params,
                                    Map<String, Object> sessionAttrs) throws Exception {
        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);
        HttpSession session = null;
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);

        if (loginUser != null) {
            session = EasyMock.createNiceMock(HttpSession.class);
            EasyMock.expect(session.getAttribute("loginUser")).andReturn(loginUser).anyTimes();
            for (Map.Entry<String, Object> e : sessionAttrs.entrySet()) {
                EasyMock.expect(session.getAttribute(e.getKey())).andReturn(e.getValue()).anyTimes();
            }
            EasyMock.replay(session);
            EasyMock.expect(req.getSession(false)).andReturn(session).anyTimes();
            EasyMock.expect(req.getSession()).andReturn(session).anyTimes();
            EasyMock.expect(req.getSession(EasyMock.anyBoolean())).andReturn(session).anyTimes();
        } else {
            EasyMock.expect(req.getSession(false)).andReturn(null).anyTimes();
        }
        EasyMock.expect(req.getRequestURI()).andReturn(uri).anyTimes();
        EasyMock.expect(req.getContextPath()).andReturn("/exam-system").anyTimes();
        EasyMock.expect(req.getRemoteAddr()).andReturn("127.0.0.1").anyTimes();
        EasyMock.expect(req.getHeader("X-Forwarded-For")).andReturn(null).anyTimes();
        EasyMock.expect(req.getHeader("X-Real-IP")).andReturn(null).anyTimes();
        String sp = uri != null && uri.startsWith("/exam-system") ? uri.substring("/exam-system".length()) : uri;
        EasyMock.expect(req.getServletPath()).andReturn(sp).anyTimes();
        for (Map.Entry<String, String> e : params.entrySet()) {
            EasyMock.expect(req.getParameter(e.getKey())).andReturn(e.getValue()).anyTimes();
        }
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();
        EasyMock.replay(req, resp);
        return new Exchange(req, resp, session, sw, pw);
    }

    public static Exchange exchange(User loginUser, String uri) throws Exception {
        return exchange(loginUser, uri, new HashMap<>());
    }

    public static User adminUser() {
        User u = new User();
        u.setId(1);
        u.setUsername("admin");
        u.setPassword("x");
        u.setName("管理员");
        u.setRole(1);
        u.setIsAdmin(1);
        return u;
    }

    public static User teacherUser() {
        User u = new User();
        u.setId(2);
        u.setUsername("teacher01");
        u.setPassword("x");
        u.setName("教师一");
        u.setRole(2);
        u.setIsAdmin(0);
        return u;
    }

    public static User studentUser(int id, String studentNo, String name) {
        User u = new User();
        u.setId(id);
        u.setUsername(studentNo);
        u.setPassword("x");
        u.setName(name);
        u.setRole(3);
        u.setIsAdmin(0);
        return u;
    }

    public static void setField(Object target, String name, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("setField failed: " + name, e);
        }
    }

    public static void setFieldInClass(Object target, Class<?> clazz, String name, Object value) {
        try {
            Field f = clazz.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("setField failed: " + name, e);
        }
    }

    public static Map<String, String> params(String... kv) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(kv[i], kv[i + 1]);
        }
        return map;
    }
}