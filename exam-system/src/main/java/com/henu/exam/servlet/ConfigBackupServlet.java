package com.henu.exam.servlet;

import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import com.henu.exam.util.XmlConfigUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统配置的 XML 备份与恢复（角色 9：XML 文件访问）
 * <p>
 * GET  /api/config/exportXml 把 system_config 全表导出为 XML 文件下载
 * POST /api/config/importXml 上传 XML 文件，校验后写回 system_config
 * <p>
 * 仅管理员可用；导入前先整体校验（未知配置项、非法取值直接拒绝），
 * 全部通过后才落库，避免出现"改了一半"的中间状态。
 */
public class ConfigBackupServlet extends HttpServlet {

    private static final Logger log = LogUtil.getLogger(ConfigBackupServlet.class);

    // 保证导入文件不会过大（web.xml 里也配了 256KB 上限）
    private static final long MAX_IMPORT_BYTES = 256 * 1024L;

    private final SystemConfigDao configDao = new SystemConfigDao();

    // ==================== 导出 ====================

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!AuthUtil.isAdmin(req.getSession(false))) {
            writeJson(resp, 403, "仅管理员可访问");
            return;
        }

        try {
            Map<String, String> all = configDao.getAll();
            if (all == null || all.isEmpty()) {
                writeJson(resp, 400, "暂无可导出的配置项");
                return;
            }

            Map<String, String> ordered = new LinkedHashMap<>(all);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            int count = XmlConfigUtil.write(ordered, buffer);
            byte[] bytes = buffer.toByteArray();

            String fileName = XmlConfigUtil.defaultFileName();
            resp.setContentType("application/xml;charset=UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            resp.setContentLength(bytes.length);
            resp.getOutputStream().write(bytes);
            resp.getOutputStream().flush();

            log.info("系统配置导出 XML 成功, 项数={}, 文件={}", count, fileName);
        } catch (Exception e) {
            log.error("系统配置导出 XML 失败", e);
            writeJson(resp, 500, "导出失败，请稍后重试");
        }
    }

    // ==================== 导入 ====================

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!AuthUtil.isAdmin(req.getSession(false))) {
            writeJson(resp, 403, "仅管理员可访问");
            return;
        }

        try {
            Part part;
            try {
                part = req.getPart("file");
            } catch (Exception e) {
                log.warn("系统配置导入：请求不是合法的 multipart 表单", e);
                writeJson(resp, 400, "请通过页面选择 XML 文件上传");
                return;
            }

            if (part == null || part.getSize() <= 0) {
                writeJson(resp, 400, "未选择文件");
                return;
            }
            if (part.getSize() > MAX_IMPORT_BYTES) {
                writeJson(resp, 400, "文件过大，配置文件应小于 256KB");
                return;
            }

            Map<String, String> imported;
            try (InputStream in = part.getInputStream()) {
                imported = XmlConfigUtil.read(in);
            } catch (IllegalArgumentException e) {
                writeJson(resp, 400, e.getMessage());
                return;
            }

            Map<String, String> existing = configDao.getAll();
            if (existing == null || existing.isEmpty()) {
                writeJson(resp, 400, "系统配置表为空，无法导入");
                return;
            }

            // 第一步：整体校验，任何一项不合法都不落库
            for (Map.Entry<String, String> entry : imported.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue() == null ? "" : entry.getValue().trim();

                if (!existing.containsKey(key)) {
                    writeJson(resp, 400, "未知配置项：" + key);
                    return;
                }
                String invalid = ConfigServlet.validate(key, value);
                if (invalid != null) {
                    writeJson(resp, 400, invalid);
                    return;
                }
            }

            // 第二步：全部合法后再更新，统计真正改动的条数
            int updated = 0;
            for (Map.Entry<String, String> entry : imported.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue() == null ? "" : entry.getValue().trim();
                if (value.equals(existing.get(key))) {
                    continue;
                }
                if (configDao.update(key, value) > 0) {
                    updated++;
                }
            }

            log.info("系统配置导入 XML 成功, 文件={}, 条目={}, 实际更新={}", part.getSubmittedFileName(),
                    imported.size(), updated);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("total", imported.size());
            data.put("updated", updated);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("code", 200);
            result.put("msg", "导入成功，已更新 " + updated + " 项");
            result.put("data", data);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            log.error("系统配置导入 XML 失败", e);
            writeJson(resp, 500, "导入失败，请稍后重试");
        }
    }

    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}
