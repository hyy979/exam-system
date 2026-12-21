package com.henu.exam.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

// 数据库连接工具类：封装连接获取、资源关闭操作
public class DBUtil {
    private static final Logger log = LogUtil.getLogger(DBUtil.class);

    private static String driver;
    private static String url;
    private static String username;
    private static String password;

    // 连接池：并发提交时复用连接，避免每次请求都新建 MySQL socket
    private static HikariDataSource dataSource;

    // 仅测试使用：允许单元测试注入 Mock Connection；生产环境保持 null
    private static ConnectionProvider connectionProvider;

    public interface ConnectionProvider {
        Connection getConnection() throws SQLException;
    }

    public static void setConnectionProvider(ConnectionProvider provider) {
        connectionProvider = provider;
    }

    public static void clearConnectionProvider() {
        connectionProvider = null;
    }

    static {
        HikariDataSource ds = null;
        try {
            InputStream is = DBUtil.class.getResourceAsStream("/db.properties");
            Properties prop = new Properties();
            prop.load(is);

            driver = prop.getProperty("jdbc.driver");
            url = prop.getProperty("jdbc.url");
            username = prop.getProperty("jdbc.username");
            password = prop.getProperty("jdbc.password");

            Class.forName(driver);

            HikariConfig cfg = new HikariConfig();
            cfg.setDriverClassName(driver);
            cfg.setJdbcUrl(url);
            cfg.setUsername(username);
            cfg.setPassword(password);
            cfg.setPoolName("examPool");
            // 连接池参数可在 db.properties 覆盖；默认值按 200 并发提交的实测结果设定
            cfg.setMaximumPoolSize(Integer.parseInt(prop.getProperty("pool.maximum_pool_size", "40")));
            cfg.setMinimumIdle(Integer.parseInt(prop.getProperty("pool.minimum_idle", "10")));
            cfg.setConnectionTimeout(Long.parseLong(prop.getProperty("pool.connection_timeout_ms", "5000")));
            cfg.setIdleTimeout(Long.parseLong(prop.getProperty("pool.idle_timeout_ms", "600000")));
            cfg.setMaxLifetime(Long.parseLong(prop.getProperty("pool.max_lifetime_ms", "1800000")));
            ds = new HikariDataSource(cfg);
            log.info("数据库连接池已启动, pool=examPool, maximumPoolSize={}", cfg.getMaximumPoolSize());
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            log.warn("数据库连接池初始化失败，回退为每次新建连接", e);
            ds = null;
        }
        dataSource = ds;
    }

    public static Connection getConnection() throws SQLException {
        if (connectionProvider != null) {
            return connectionProvider.getConnection();
        }
        if (dataSource != null) {
            return dataSource.getConnection();
        }
        return DriverManager.getConnection(url, username, password);
    }

    public static void close(ResultSet rs, Statement stmt, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                log.warn("关闭 ResultSet 失败", e);
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                log.warn("关闭 Statement 失败", e);
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                log.warn("关闭 Connection 失败", e);
            }
        }
    }

    public static void close(Statement stmt, Connection conn) {
        close(null, stmt, conn);
    }

    public static void close(Connection conn) {
        close(null, null, conn);
    }

    public static int executeUpdate(String sql, Object... params) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            return pstmt.executeUpdate();
        } finally {
            close(pstmt, conn);
        }
    }

    public static Map<String, Object> queryOne(String sql, Object... params) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            rs = pstmt.executeQuery();
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            if (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                return row;
            }
            return null;
        } finally {
            close(rs, pstmt, conn);
        }
    }

    public static java.util.List<Map<String, Object>> queryList(String sql, Object... params) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        java.util.List<Map<String, Object>> list = new java.util.ArrayList<>();
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql);
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            rs = pstmt.executeQuery();
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= columnCount; i++) {
                    String columnName = metaData.getColumnLabel(i);
                    Object value = rs.getObject(i);
                    row.put(columnName, value);
                }
                list.add(row);
            }
            return list;
        } finally {
            close(rs, pstmt, conn);
        }
    }

    public static void executeBatch(String sql, java.util.List<Object[]> paramsList) throws SQLException {
        try (Connection conn = getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    for (Object[] params : paramsList) {
                        for (int i = 0; i < params.length; i++) {
                            pstmt.setObject(i + 1, params[i]);
                        }
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                if (conn != null) {
                    try {
                        conn.rollback();
                    } catch (SQLException ex) {
                        log.warn("批量执行回滚失败", ex);
                    }
                }
                throw e;
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        }
    }
}