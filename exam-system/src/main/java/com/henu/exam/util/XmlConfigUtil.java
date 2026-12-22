package com.henu.exam.util;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.ErrorHandler;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统配置与 XML 文件互转（角色 9：XML 文件访问）
 * <p>
 * 写出格式：
 * <pre>
 * &lt;?xml version="1.0" encoding="UTF-8"?&gt;
 * &lt;exam-config version="1.0" exportedAt="2026-12-22 10:30:00"&gt;
 *   &lt;item key="page_size" value="10"/&gt;
 * &lt;/exam-config&gt;
 * </pre>
 * 读取时校验根节点与 key 唯一性，并禁用外部实体（防 XXE）。
 */
public final class XmlConfigUtil {

    public static final String ROOT_TAG = "exam-config";
    public static final String ITEM_TAG = "item";
    public static final String ATTR_KEY = "key";
    public static final String ATTR_VALUE = "value";
    public static final String ATTR_VERSION = "version";
    public static final String ATTR_EXPORTED_AT = "exportedAt";

    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter TEXT_TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private XmlConfigUtil() {
    }

    // ==================== 写 ====================

    /**
     * 把配置键值对写成 XML 文件，返回写入的条目数
     */
    public static int write(Map<String, String> config, File target) throws Exception {
        if (target == null) {
            throw new IllegalArgumentException("目标文件不能为空");
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("无法创建目录：" + parent.getAbsolutePath());
        }
        try (OutputStream out = new java.io.FileOutputStream(target)) {
            return write(config, out);
        }
    }

    /**
     * 把配置键值对写成 XML 输出流，返回写入的条目数
     */
    public static int write(Map<String, String> config, OutputStream out) throws Exception {
        if (config == null) {
            throw new IllegalArgumentException("配置内容不能为空");
        }
        if (out == null) {
            throw new IllegalArgumentException("输出流不能为空");
        }

        Document doc = newDocumentBuilder().newDocument();
        Element root = doc.createElement(ROOT_TAG);
        root.setAttribute(ATTR_VERSION, "1.0");
        root.setAttribute(ATTR_EXPORTED_AT, LocalDateTime.now().format(TEXT_TS));
        doc.appendChild(root);

        for (Map.Entry<String, String> entry : config.entrySet()) {
            if (entry.getKey() == null || entry.getKey().trim().isEmpty()) {
                continue;
            }
            Element item = doc.createElement(ITEM_TAG);
            item.setAttribute(ATTR_KEY, entry.getKey().trim());
            item.setAttribute(ATTR_VALUE, entry.getValue() == null ? "" : entry.getValue());
            root.appendChild(item);
        }

        Transformer transformer = newTransformer();
        transformer.transform(new DOMSource(doc), new StreamResult(out));
        return config.size();
    }

    // ==================== 读 ====================

    /**
     * 读取 XML 配置文件，返回「配置键 -> 配置值」（保持文件中的顺序）
     */
    public static Map<String, String> read(File source) throws Exception {
        if (source == null || !source.isFile()) {
            throw new FileNotFoundException("配置文件不存在");
        }
        try (InputStream in = new java.io.FileInputStream(source)) {
            return read(in);
        }
    }

    /**
     * 从输入流读取 XML 配置文件
     */
    public static Map<String, String> read(InputStream in) throws Exception {
        if (in == null) {
            throw new IllegalArgumentException("输入流不能为空");
        }

        Document doc;
        try {
            doc = newDocumentBuilder().parse(in);
        } catch (Exception e) {
            throw new IllegalArgumentException("XML 解析失败，请确认是系统导出的配置文件", e);
        }

        Element root = doc.getDocumentElement();
        if (root == null || !ROOT_TAG.equals(root.getNodeName())) {
            throw new IllegalArgumentException("不是本系统的配置文件（根节点应为 " + ROOT_TAG + "）");
        }

        Map<String, String> map = new LinkedHashMap<>();
        NodeList items = root.getElementsByTagName(ITEM_TAG);
        for (int i = 0; i < items.getLength(); i++) {
            Element item = (Element) items.item(i);
            String key = item.getAttribute(ATTR_KEY);
            if (key == null || key.trim().isEmpty()) {
                throw new IllegalArgumentException("第 " + (i + 1) + " 个配置项缺少 key 属性");
            }
            key = key.trim();
            if (map.containsKey(key)) {
                throw new IllegalArgumentException("配置项重复：" + key);
            }
            map.put(key, item.getAttribute(ATTR_VALUE));
        }

        if (map.isEmpty()) {
            throw new IllegalArgumentException("配置文件中没有任何配置项");
        }
        return map;
    }

    /**
     * 生成默认导出文件名，例如 exam-config-20261222-103000.xml
     */
    public static String defaultFileName() {
        return "exam-config-" + LocalDateTime.now().format(FILE_TS) + ".xml";
    }

    // ==================== 内部工具 ====================

    private static DocumentBuilder newDocumentBuilder() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        // 防 XXE：禁止 DOCTYPE 与外部实体
        setFeatureQuietly(factory, "http://apache.org/xml/features/disallow-doctype-decl", true);
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-general-entities", false);
        setFeatureQuietly(factory, "http://xml.org/sax/features/external-parameter-entities", false);
        setFeatureQuietly(factory, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        setAttributeQuietly(factory, XMLConstants.ACCESS_EXTERNAL_DTD, "");
        setAttributeQuietly(factory, XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setNamespaceAware(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        // 用自定义错误处理器，避免解析失败时 JDK 默认处理器往控制台打一堆报错
        builder.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException exception) {
                // 警告忽略
            }

            @Override
            public void error(SAXParseException exception) throws SAXException {
                throw exception;
            }

            @Override
            public void fatalError(SAXParseException exception) throws SAXException {
                throw exception;
            }
        });
        return builder;
    }

    private static Transformer newTransformer() throws Exception {
        TransformerFactory factory = TransformerFactory.newInstance();
        // 防 XXE：禁止读取外部 DTD / 样式表
        try {
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        } catch (IllegalArgumentException ignore) {
            // 部分实现不支持该属性，忽略
        }
        try {
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        } catch (IllegalArgumentException ignore) {
            // 部分实现不支持该属性，忽略
        }
        Transformer transformer = factory.newTransformer();
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.STANDALONE, "no");
        try {
            transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
        } catch (IllegalArgumentException ignore) {
            // 缩进属性仅部分实现支持，忽略
        }
        return transformer;
    }

    private static void setFeatureQuietly(DocumentBuilderFactory factory, String name, boolean value) {
        try {
            factory.setFeature(name, value);
        } catch (Exception ignore) {
            // 解析器不支持该特性时忽略，不影响功能
        }
    }

    private static void setAttributeQuietly(DocumentBuilderFactory factory, String name, Object value) {
        try {
            factory.setAttribute(name, value);
        } catch (Exception ignore) {
            // 解析器不支持该属性时忽略
        }
    }
}
