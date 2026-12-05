package com.henu.exam.dao;

import com.henu.exam.entity.LoginBind;
import com.henu.exam.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map; // 👈 就是缺了这个，加上就好了

public class LoginBindDao {

    // 查询某场考试的所有登录绑定记录
    public List<LoginBind> listByExamId(Integer examId) throws SQLException {
        String sql = "select id, exam_id as examId, student_id as studentId, ip_address as ipAddress, login_time as loginTime from login_bind where exam_id = ?";
        List<LoginBind> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, examId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                LoginBind bind = new LoginBind();
                bind.setId(rs.getInt("id"));
                bind.setExamId(rs.getInt("examId"));
                bind.setStudentId(rs.getInt("studentId"));
                bind.setIpAddress(rs.getString("ipAddress"));
                bind.setLoginTime(rs.getObject("loginTime", java.time.LocalDateTime.class));
                list.add(bind);
            }
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
        return list;
    }

    // 检查某学生在某场考试是否绑定了 IP
    public boolean checkBind(Integer examId, Integer studentId) throws SQLException {
        // 起个别名 cnt，方便直接 get
        String sql = "select count(1) as cnt from login_bind where exam_id = ? and student_id = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, examId, studentId);
        if (map == null || map.isEmpty()) return false;

        // 安全获取 count 值，防止类型强转错误
        Object cntObj = map.get("cnt");
        if (cntObj instanceof Number) {
            return ((Number) cntObj).intValue() > 0;
        }
        return false;
    }
}