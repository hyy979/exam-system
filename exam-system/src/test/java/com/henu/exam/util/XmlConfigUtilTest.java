package com.henu.exam.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 角色 9：XML 文件访问 —— 配置读写工具类测试
 */
public class XmlConfigUtilTest {

    @TempDir
    Path tempDir;

    private Map<String, String> sample() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("allow_teacher_clean", "1");
        map.put("page_size", "10");
        map.put("timer_interval", "60");
        return map;
    }

    @Test
    public void testWriteThenReadRoundTrip() throws Exception {
        File xml = tempDir.resolve("config.xml").toFile();

        int count = XmlConfigUtil.write(sample(), xml);

        assertEquals(3, count);
        assertTrue(xml.exists() && xml.length() > 0);

        Map<String, String> back = XmlConfigUtil.read(xml);
        assertEquals(sample(), back);
        // 保持写入顺序
        assertEquals("allow_teacher_clean", back.keySet().iterator().next());
    }

    @Test
    public void testFileContainsUtf8HeaderAndRoot() throws Exception {
        File xml = tempDir.resolve("header.xml").toFile();
        XmlConfigUtil.write(sample(), xml);

        String text = new String(Files.readAllBytes(xml.toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("<?xml version=\"1.0\" encoding=\"UTF-8\""));
        assertTrue(text.contains("<exam-config"));
        assertTrue(text.contains("key=\"page_size\" value=\"10\""));
    }

    @Test
    public void testSpecialCharactersAreEscaped() throws Exception {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("notice_text", "a<b & c>d \"quote\"");

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        XmlConfigUtil.write(map, out);

        // 原始 & < > 不应以裸字符出现在 XML 中
        String text = out.toString("UTF-8");
        assertFalse(text.contains("a<b & c>d"));

        Map<String, String> back = XmlConfigUtil.read(
                new ByteArrayInputStream(out.toByteArray()));
        assertEquals("a<b & c>d \"quote\"", back.get("notice_text"));
    }

    @Test
    public void testReadRejectsWrongRoot() {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><other><item key=\"a\" value=\"1\"/></other>";
        Exception e = assertThrows(IllegalArgumentException.class, () ->
                XmlConfigUtil.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));
        assertTrue(e.getMessage().contains("exam-config"));
    }

    @Test
    public void testReadRejectsDuplicateKey() {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><exam-config>"
                + "<item key=\"page_size\" value=\"10\"/>"
                + "<item key=\"page_size\" value=\"20\"/>"
                + "</exam-config>";
        Exception e = assertThrows(IllegalArgumentException.class, () ->
                XmlConfigUtil.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))));
        assertTrue(e.getMessage().contains("重复"));
    }

    @Test
    public void testReadRejectsMissingKeyAndEmptyConfig() {
        String noKey = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><exam-config><item value=\"1\"/></exam-config>";
        Exception e1 = assertThrows(IllegalArgumentException.class, () ->
                XmlConfigUtil.read(new ByteArrayInputStream(noKey.getBytes(StandardCharsets.UTF_8))));
        assertTrue(e1.getMessage().contains("缺少 key"));

        String empty = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><exam-config></exam-config>";
        Exception e2 = assertThrows(IllegalArgumentException.class, () ->
                XmlConfigUtil.read(new ByteArrayInputStream(empty.getBytes(StandardCharsets.UTF_8))));
        assertTrue(e2.getMessage().contains("没有任何配置项"));
    }

    @Test
    public void testReadRejectsDoctypeToPreventXxe() {
        String xxe = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<!DOCTYPE exam-config [<!ENTITY xxe SYSTEM \"file:///c:/windows/win.ini\">]>"
                + "<exam-config><item key=\"page_size\" value=\"&xxe;\"/></exam-config>";
        assertThrows(IllegalArgumentException.class, () ->
                XmlConfigUtil.read(new ByteArrayInputStream(xxe.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    public void testReadMissingFile() {
        File missing = tempDir.resolve("nope.xml").toFile();
        assertThrows(java.io.FileNotFoundException.class, () -> XmlConfigUtil.read(missing));
    }

    @Test
    public void testWriteCreatesParentDirectoryAndDefaultFileName() throws Exception {
        File nested = tempDir.resolve("a/b/config.xml").toFile();
        XmlConfigUtil.write(sample(), nested);
        assertTrue(nested.isFile());

        String name = XmlConfigUtil.defaultFileName();
        assertTrue(name.startsWith("exam-config-"));
        assertTrue(name.endsWith(".xml"));
    }
}
