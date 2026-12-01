package com.henu.exam.dao;

import com.henu.exam.entity.LoginBind;
import com.henu.exam.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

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
}