package com.henu.exam.dao;

import com.henu.exam.entity.User;
import com.henu.exam.util.DBUtil;
import com.henu.exam.util.MD5Util;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 用户数据访问层
public class UserDao {

    // 根据用户名查询用户
    public User getByUsername(String username) throws SQLException {
        String sql = "select id, username, password, name, role, is_admin as isAdmin from user where username = ?";
        return mapToUser(DBUtil.queryOne(sql, username));
    }

    // 根据ID查询用户
    public User getById(Integer id) throws SQLException {
        String sql = "select id, username, password, name, role, is_admin as isAdmin from user where id = ?";
        return mapToUser(DBUtil.queryOne(sql, id));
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

    // 新增用户（教师或管理员）
    public int insertUser(User user) throws SQLException {
        String sql = "insert into user (username, password, name, role, is_admin) values (?,?,?,?,?)";
        return DBUtil.executeUpdate(sql,
                user.getUsername(),
                user.getPassword(),
                user.getName(),
                user.getRole(),
                user.getIsAdmin());
    }

    // 修改教师基本信息（仅 role=2 的教师）
    public int updateTeacher(User user) throws SQLException {
        String sql = "update user set username = ?, name = ? where id = ? and role = 2";
        return DBUtil.executeUpdate(sql, user.getUsername(), user.getName(), user.getId());
    }

    // 删除用户
    public int deleteById(Integer id) throws SQLException {
        String sql = "delete from user where id = ?";
        return DBUtil.executeUpdate(sql, id);
    }

    // 修改管理员标识：只改 is_admin，不改 role
    public int updateIsAdmin(Integer id, Integer isAdmin) throws SQLException {
        String sql = "update user set is_admin = ? where id = ?";
        return DBUtil.executeUpdate(sql, isAdmin, id);
    }

    // 取消管理员：role=1 的账号降级为教师账号
    public int demoteAdmin(Integer id) throws SQLException {
        String sql = "update user set role = 2, is_admin = 0 where id = ? and role = 1";
        return DBUtil.executeUpdate(sql, id);
    }

    // 分页查询教师列表（role=2），支持工号/姓名模糊搜索
    public List<User> listTeachers(String keyword, int offset, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "select id, username, name, role, is_admin as isAdmin from user where role = 2");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (username like ? or name like ?)");
            String k = "%" + keyword.trim() + "%";
            params.add(k);
            params.add(k);
        }

        sql.append(" order by id desc limit ?, ?");
        params.add(offset);
        params.add(limit);

        List<Map<String, Object>> maps = DBUtil.queryList(sql.toString(), params.toArray());
        List<User> list = new ArrayList<>();
        for (Map<String, Object> map : maps) {
            list.add(mapToUser(map));
        }
        return list;
    }

    // 统计教师总数
    public int countTeachers(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("select count(*) as cnt from user where role = 2");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (username like ? or name like ?)");
            String k = "%" + keyword.trim() + "%";
            params.add(k);
            params.add(k);
        }

        return getCount(DBUtil.queryOne(sql.toString(), params.toArray()));
    }

    // 分页查询管理员列表（role=1 或 is_admin=1），支持工号/姓名模糊搜索
    public List<User> listAdmins(String keyword, int offset, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "select id, username, name, role, is_admin as isAdmin from user where (role = 1 or is_admin = 1)");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (username like ? or name like ?)");
            String k = "%" + keyword.trim() + "%";
            params.add(k);
            params.add(k);
        }

        sql.append(" order by id desc limit ?, ?");
        params.add(offset);
        params.add(limit);

        List<Map<String, Object>> maps = DBUtil.queryList(sql.toString(), params.toArray());
        List<User> list = new ArrayList<>();
        for (Map<String, Object> map : maps) {
            list.add(mapToUser(map));
        }
        return list;
    }

    // 统计管理员总数（role=1 或 is_admin=1）
    public int countAdmins(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("select count(*) as cnt from user where (role = 1 or is_admin = 1)");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" and (username like ? or name like ?)");
            String k = "%" + keyword.trim() + "%";
            params.add(k);
            params.add(k);
        }

        return getCount(DBUtil.queryOne(sql.toString(), params.toArray()));
    }

    // 查询管理员总数（不带关键字）
    public int countAdmins() throws SQLException {
        return countAdmins(null);
    }

    private User mapToUser(Map<String, Object> map) {
        if (map == null) return null;

        User user = new User();
        user.setId((Integer) map.get("id"));
        user.setUsername((String) map.get("username"));
        user.setPassword((String) map.get("password"));
        user.setName((String) map.get("name"));

        Object role = map.get("role");
        user.setRole(role instanceof Number ? ((Number) role).intValue() : null);

        Object isAdmin = map.get("isAdmin");
        user.setIsAdmin(isAdmin instanceof Number ? ((Number) isAdmin).intValue() : null);

        return user;
    }

    private int getCount(Map<String, Object> map) {
        if (map == null) return 0;
        Object v = map.get("cnt");
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }
}