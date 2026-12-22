package com.henu.exam.servlet;

import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

// #48 系统配置读写：仅管理员
public class ConfigServlet extends HttpServlet {

    private static final Logger log = LogUtil.getLogger(ConfigServlet.class);
    private SystemConfigDao configDao = new SystemConfigDao();

    // 只能填 0/1 的开关项
    private static final Set<String> BOOLEAN_KEYS = Set.of("allow_teacher_clean");
    // 必须为非负整数的配置项
    private static final Set<String> INT_KEYS = Set.of(
            "manual_open_threshold", "page_size", "timer_interval",
            "upload_max_size", "upload_min_size", "notice_keep_minutes");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isAdmin(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "仅管理员可访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            result.put("code", 200);
            result.put("msg", "查询成功");
            result.put("data", configDao.listAllWithDescription());
        } catch (Exception e) {
            log.error("查询系统配置发生系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isAdmin(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "仅管理员可访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            // 请求体为平铺 JSON：配置键 -> 配置值
            @SuppressWarnings("unchecked")
            Map<String, String> body = JsonUtil.getMapper().readValue(
                    req.getInputStream(), Map.class);

            if (body == null || body.isEmpty()) {
                result.put("code", 400);
                result.put("msg", "提交的配置为空");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            // 白名单：只允许更新库里已存在的配置项，不能随便新增键
            Set<String> existingKeys = configDao.getAll().keySet();

            int updated = 0;
            for (Map.Entry<String, String> entry : body.entrySet()) {
                String key = entry.getKey() == null ? "" : entry.getKey().trim();
                String value = entry.getValue() == null ? "" : entry.getValue().trim();

                if (!existingKeys.contains(key)) {
                    result.put("code", 400);
                    result.put("msg", "未知配置项：" + key);
                    resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                    return;
                }

                String invalid = validate(key, value);
                if (invalid != null) {
                    result.put("code", 400);
                    result.put("msg", invalid);
                    resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                    return;
                }

                int rows = configDao.update(key, value);
                if (rows > 0) {
                    updated++;
                }
            }

            log.info("系统配置已更新, 更新项数={}", updated);
            result.put("code", 200);
            result.put("msg", "保存成功");
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("updated", updated);
            result.put("data", data);
        } catch (Exception e) {
            log.error("保存系统配置发生系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    // 返回校验失败提示，null 表示通过
    // 改为包内可见，供 ConfigBackupServlet 的 XML 导入复用同一套校验口径
    static String validate(String key, String value) {
        if (BOOLEAN_KEYS.contains(key)) {
            if (!"0".equals(value) && !"1".equals(value)) {
                return "配置项 " + key + " 只能为 0 或 1";
            }
            return null;
        }
        if (INT_KEYS.contains(key)) {
            int num;
            try {
                num = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return "配置项 " + key + " 必须为整数";
            }
            if (num < 0) {
                return "配置项 " + key + " 不能为负数";
            }
            if ("timer_interval".equals(key) && num < 10) {
                return "定时任务检查周期不能小于 10 秒";
            }
        }
        return null;
    }
}
