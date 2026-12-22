package com.henu.exam.servlet;

import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.User;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static com.henu.exam.servlet.ServletTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 角色 9：XML 文件访问 —— 配置 XML 备份/恢复接口测试
 */
public class ConfigBackupServletTest {

    private final SystemConfigDao configDao = EasyMock.createNiceMock(SystemConfigDao.class);

    private ConfigBackupServlet servlet() {
        ConfigBackupServlet s = new ConfigBackupServlet();
        setField(s, "configDao", configDao);
        return s;
    }

    private Map<String, String> existing() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("allow_teacher_clean", "1");
        m.put("page_size", "10");
        m.put("timer_interval", "60");
        return m;
    }

    private String xmlOf(String... kv) {
        StringBuilder sb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><exam-config>");
        for (int i = 0; i + 1 < kv.length; i += 2) {
            sb.append("<item key=\"").append(kv[i]).append("\" value=\"").append(kv[i + 1]).append("\"/>");
        }
        return sb.append("</exam-config>").toString();
    }

    private ServletInputStream stream(byte[] data) {
        ByteArrayInputStream bais = new ByteArrayInputStream(data);
        return new ServletInputStream() {
            @Override public boolean isFinished() { return bais.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(ReadListener readListener) { }
            @Override public int read() { return bais.read(); }
        };
    }

    // 统一构造一次请求：GET 走输出流，POST 走 writer + Part
    private String call(boolean post, User user, Part part, boolean partThrows) throws Exception {
        ConfigBackupServlet s = servlet();
        HttpServletRequest req = EasyMock.createNiceMock(HttpServletRequest.class);
        HttpServletResponse resp = EasyMock.createNiceMock(HttpServletResponse.class);

        if (user != null) {
            HttpSession session = EasyMock.createNiceMock(HttpSession.class);
            EasyMock.expect(session.getAttribute("loginUser")).andReturn(user).anyTimes();
            EasyMock.expect(req.getSession(false)).andReturn(session).anyTimes();
            EasyMock.replay(session);
        } else {
            EasyMock.expect(req.getSession(false)).andReturn(null).anyTimes();
        }

        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        ServletOutputStream sos = new ServletOutputStream() {
            @Override public boolean isReady() { return true; }
            @Override public void setWriteListener(WriteListener writeListener) { }
            @Override public void write(int b) { outBytes.write(b); }
        };
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        EasyMock.expect(resp.getOutputStream()).andReturn(sos).anyTimes();
        EasyMock.expect(resp.getWriter()).andReturn(pw).anyTimes();

        if (post) {
            if (partThrows) {
                EasyMock.expect(req.getPart("file")).andThrow(new ServletException("not multipart")).anyTimes();
            } else {
                EasyMock.expect(req.getPart("file")).andReturn(part).anyTimes();
            }
        }

        EasyMock.replay(req, resp);
        if (post) {
            s.doPost(req, resp);
        } else {
            s.doGet(req, resp);
        }
        pw.flush();
        return outBytes.size() > 0 ? outBytes.toString("UTF-8") : sw.toString();
    }

    private Part part(byte[] data, String fileName) throws Exception {
        Part p = EasyMock.createNiceMock(Part.class);
        EasyMock.expect(p.getSize()).andReturn((long) data.length).anyTimes();
        EasyMock.expect(p.getSubmittedFileName()).andReturn(fileName).anyTimes();
        EasyMock.expect(p.getInputStream()).andReturn(stream(data)).anyTimes();
        EasyMock.replay(p);
        return p;
    }

    @Test
    public void testExportForbiddenForTeacher() throws Exception {
        String body = call(false, teacherUser(), null, false);
        assertTrue(body.contains("\"code\":403"));
        assertTrue(body.contains("仅管理员可访问"));
    }

    @Test
    public void testExportSuccessReturnsXml() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.replay(configDao);

        String body = call(false, adminUser(), null, false);
        assertTrue(body.contains("<exam-config"));
        assertTrue(body.contains("key=\"page_size\" value=\"10\""));
        assertTrue(body.contains("key=\"timer_interval\" value=\"60\""));
    }

    @Test
    public void testExportEmptyConfigReturns400() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(new LinkedHashMap<>()).anyTimes();
        EasyMock.replay(configDao);

        assertTrue(call(false, adminUser(), null, false).contains("暂无可导出的配置项"));
    }

    @Test
    public void testImportSuccessOnlyCountsChangedRows() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.expect(configDao.update("page_size", "20")).andReturn(1).anyTimes();
        EasyMock.replay(configDao);

        byte[] data = xmlOf("page_size", "20", "timer_interval", "60")
                .getBytes(StandardCharsets.UTF_8);
        String body = call(true, adminUser(), part(data, "config.xml"), false);

        assertTrue(body.contains("\"code\":200"));
        assertTrue(body.contains("已更新 1 项"));
        assertTrue(body.contains("\"total\":2"));
    }

    @Test
    public void testImportRejectsUnknownKey() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.replay(configDao);

        byte[] data = xmlOf("not_exists", "1").getBytes(StandardCharsets.UTF_8);
        String body = call(true, adminUser(), part(data, "config.xml"), false);
        assertTrue(body.contains("未知配置项：not_exists"));
    }

    @Test
    public void testImportRejectsInvalidValue() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.replay(configDao);

        byte[] data = xmlOf("timer_interval", "5").getBytes(StandardCharsets.UTF_8);
        assertTrue(call(true, adminUser(), part(data, "config.xml"), false).contains("不能小于 10 秒"));

        byte[] bad = xmlOf("allow_teacher_clean", "2").getBytes(StandardCharsets.UTF_8);
        assertTrue(call(true, adminUser(), part(bad, "config.xml"), false).contains("只能为 0 或 1"));
    }

    @Test
    public void testImportRejectsMalformedXml() throws Exception {
        EasyMock.expect(configDao.getAll()).andReturn(existing()).anyTimes();
        EasyMock.replay(configDao);

        byte[] data = "<not-our-file/>".getBytes(StandardCharsets.UTF_8);
        assertTrue(call(true, adminUser(), part(data, "config.xml"), false).contains("不是本系统的配置文件"));
    }

    @Test
    public void testImportRejectsEmptyFileAndNonMultipart() throws Exception {
        String empty = call(true, adminUser(), part(new byte[0], "config.xml"), false);
        assertTrue(empty.contains("未选择文件"));

        String notMultipart = call(true, adminUser(), null, true);
        assertTrue(notMultipart.contains("请通过页面选择 XML 文件上传"));
    }

    @Test
    public void testImportForbiddenForNonAdmin() throws Exception {
        byte[] data = xmlOf("page_size", "20").getBytes(StandardCharsets.UTF_8);
        String body = call(true, teacherUser(), part(data, "config.xml"), false);
        assertTrue(body.contains("\"code\":403"));
    }
}
