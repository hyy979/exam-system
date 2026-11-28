package com.henu.exam.util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.Properties;
import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.util.HashMap;
import java.util.Map;

// 数据库连接工具类：封装连接获取、资源关闭操作
public class DBUtil {

    private static String driver;
    private static String url;
    private static String username;
    private static String password;

    // 静态代码块：类加载时读取配置文件，注册驱动
    static {
        try {
            // 读取classpath下的db.properties
            InputStream is = DBUtil.class.getResourceAsStream("/db.properties");
            Properties prop = new Properties();
            prop.load(is);

            driver = prop.getProperty("jdbc.driver");
            url = prop.getProperty("jdbc.url");
            username = prop.getProperty("jdbc.username");
            password = prop.getProperty("jdbc.password");

            // 注册驱动
            Class.forName(driver);
        } catch (IOException | ClassNotFoundException e) {
            throw new RuntimeException("数据库配置文件加载失败", e);
        }
    }

    // 获取数据库连接 @return Connection连接对象
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    // 关闭资源（ResultSet、Statement、Connection）
    public static void close(ResultSet rs, Statement stmt, Connection conn) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // 重载：关闭Statement和Connection（无结果集时使用）
    public static void close(Statement stmt, Connection conn) {
        close(null, stmt, conn);
    }

    // 重载：仅关闭Connection连接
    public static void close(Connection conn) {
        close(null, null, conn);
    }

    // 通用增删改方法 @param sql 要执行的SQL语句 @param params SQL占位符参数 @return 受影响的行数
    public static int executeUpdate(String sql, Object... params) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(sql);
            // 给SQL占位符依次赋值
            for (int i = 0; i < params.length; i++) {
                pstmt.setObject(i + 1, params[i]);
            }
            return pstmt.executeUpdate();
        } finally {
            close(pstmt, conn);
        }
    }

    // 通用查询方法，返回单条记录（Map形式） @param sql 要执行的查询SQL @param params SQL占位符参数 @return 单条记录的Map，无数据返回null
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
    // 通用查询方法，返回多条记录（List<Map>形式）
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

    // 通用批量插入方法
    public static void executeBatch(String sql, java.util.List<Object[]> paramsList) throws SQLException {
        // P2 规范修复：使用 try-with-resources 独立连接
        try (Connection conn = getConnection()) {
            // 记录原始的提交状态
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false); // 开启事务，提高批量插入速度
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    for (Object[] params : paramsList) {
                        for (int i = 0; i < params.length; i++) {
                            pstmt.setObject(i + 1, params[i]);
                        }
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                }
                conn.commit(); // 提交事务
            } catch (SQLException e) {
                if (conn != null) {
                    try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
                }
                throw e; // 异常抛出
            } finally {
                // 恢复原始状态，防止污染连接池
                conn.setAutoCommit(originalAutoCommit);
            }
        }
    }
}
