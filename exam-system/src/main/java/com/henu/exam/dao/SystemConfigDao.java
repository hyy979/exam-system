package com.henu.exam.dao;

import com.henu.exam.util.DBUtil;
import com.henu.exam.util.LogUtil;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayList;
import java.util.List;

// 系统配置数据访问层（#48）
// 读多写少：查询结果放进程内缓存，TTL 60 秒，写操作立即同步缓存
public class SystemConfigDao {

    private static final Logger log = LogUtil.getLogger(SystemConfigDao.class);

    // 缓存有效期：60 秒
    public static final long TTL_MILLIS = 60_000L;

    // config_key -> config_value
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();
    // config_key -> 该条缓存的过期时间戳
    private static final Map<String, Long> EXPIRE_AT = new ConcurrentHashMap<>();

    // 取配置值，未配置返回 null
    public String get(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        Long expireAt = EXPIRE_AT.get(key);
        if (expireAt != null && System.currentTimeMillis() < expireAt) {
            return CACHE.get(key);
        }
        String value = queryValue(key);
        if (value != null) {
            putCache(key, value);
        }
        return value;
    }

    // 取整数配置，取不到或格式不对返回默认值
    public int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("配置项不是合法整数, key={}, value={}, 使用默认值 {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    // 取全部配置
    public Map<String, String> getAll() {
        Map<String, String> all = new LinkedHashMap<>();
        String sql = "select config_key, config_value from system_config order by config_key";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                all.put(rs.getString("config_key"), rs.getString("config_value"));
            }
        } catch (Exception e) {
            log.error("查询系统配置失败", e);
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
        return all;
    }

    // 取全部配置（含说明），供管理员配置页展示
    public List<Map<String, String>> listAllWithDescription() {
        List<Map<String, String>> list = new ArrayList<>();
        String sql = "select config_key, config_value, description from system_config order by config_key";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("configKey", rs.getString("config_key"));
                item.put("configValue", rs.getString("config_value"));
                item.put("description", rs.getString("description"));
                list.add(item);
            }
        } catch (Exception e) {
            log.error("查询系统配置（含说明）失败", e);
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
        return list;
    }

    // 更新配置，返回影响行数
    public int update(String key, String value) {
        String sql = "update system_config set config_value = ? where config_key = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, value);
            pstmt.setString(2, key);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                // 写后立刻同步缓存，避免 60 秒内读到旧值
                putCache(key, value);
            }
            return rows;
        } catch (Exception e) {
            log.error("更新系统配置失败, key={}, value={}", key, value, e);
            return 0;
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 清空缓存，下次读重新查库
    public void refresh() {
        CACHE.clear();
        EXPIRE_AT.clear();
    }

    // 直接从库里读一条（不走缓存）
    private String queryValue(String key) {
        String sql = "select config_value from system_config where config_key = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, key);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getString("config_value");
            }
            return null;
        } catch (Exception e) {
            log.error("读取系统配置失败, key={}", key, e);
            return null;
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
    }

    // 写缓存并计算过期时间
    private void putCache(String key, String value) {
        CACHE.put(key, value);
        EXPIRE_AT.put(key, System.currentTimeMillis() + TTL_MILLIS);
    }
}
