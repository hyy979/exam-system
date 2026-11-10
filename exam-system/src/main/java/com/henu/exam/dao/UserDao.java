package com.henu.exam.dao;

import com.henu.exam.entity.User;
import com.henu.exam.util.DBUtil;
import com.henu.exam.util.MD5Util;

import java.sql.SQLException;
import java.util.Map;

// 用户数据访问层
public class UserDao {

    // 根据用户名查询用户
    public User getByUsername(String username) throws SQLException {
        String sql = "select id, username, password, name, role, is_admin as isAdmin from user where username = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, username);
        if (map == null) {
            return null;
        }
        // Map转User对象
        User user = new User();
        user.setId((Integer) map.get("id"));
        user.setUsername((String) map.get("username"));
        user.setPassword((String) map.get("password"));
        user.setName((String) map.get("name"));
        user.setRole((Integer) map.get("role"));
        user.setIsAdmin((Integer) map.get("isAdmin"));
        return user;
    }

    // 修改用户密码
    public int updatePassword(Integer userId, String newPassword) throws SQLException {
        String sql = "update user set password = ? where id = ?";
        return DBUtil.executeUpdate(sql, MD5Util.encrypt(newPassword), userId);
    }

    // 初始化默认管理员：数据库无管理员时自动插入 admin/admin
    public void initDefaultAdmin() throws SQLException {
        User admin = getByUsername("admin");
        if (admin == null) {
            String sql = "insert into user (username, password, name, role, is_admin) values (?,?,?,?,?)";
            DBUtil.executeUpdate(sql,
                    "admin",
                    MD5Util.encrypt("admin"),
                    "系统管理员",
                    1,
                    1);
        }
    }
}