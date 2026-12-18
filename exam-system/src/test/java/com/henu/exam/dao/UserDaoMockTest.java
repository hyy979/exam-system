package com.henu.exam.dao;

import com.henu.exam.entity.User;
import com.henu.exam.util.DBUtil;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

public class UserDaoMockTest {

    private static final String SQL =
            "select id, username, password, name, role, is_admin as isAdmin from user where username = ?";

    @AfterEach
    public void tearDown() {
        DBUtil.clearConnectionProvider();
    }

    @Test
    public void testGetByUsernameSuccess() throws Exception {
        Connection conn = EasyMock.createMock(Connection.class);
        PreparedStatement pstmt = EasyMock.createMock(PreparedStatement.class);
        ResultSet rs = EasyMock.createMock(ResultSet.class);
        ResultSetMetaData meta = EasyMock.createMock(ResultSetMetaData.class);

        EasyMock.expect(conn.prepareStatement(SQL)).andReturn(pstmt);
        pstmt.setObject(1, "admin");
        EasyMock.expectLastCall().once();
        EasyMock.expect(pstmt.executeQuery()).andReturn(rs);

        EasyMock.expect(rs.getMetaData()).andReturn(meta);
        EasyMock.expect(meta.getColumnCount()).andReturn(6);
        EasyMock.expect(rs.next()).andReturn(true);

        String[] labels = {"id", "username", "password", "name", "role", "isAdmin"};
        Object[] values = {1, "admin", "21232f297a57a5a743894a0e4a801fc3", "系统管理员", 1, 1};

        for (int i = 0; i < 6; i++) {
            EasyMock.expect(meta.getColumnLabel(i + 1)).andReturn(labels[i]);
            EasyMock.expect(rs.getObject(i + 1)).andReturn(values[i]);
        }

        rs.close();
        EasyMock.expectLastCall().once();
        pstmt.close();
        EasyMock.expectLastCall().once();
        conn.close();
        EasyMock.expectLastCall().once();

        EasyMock.replay(conn, pstmt, rs, meta);
        DBUtil.setConnectionProvider(() -> conn);

        UserDao dao = new UserDao();
        User user = dao.getByUsername("admin");

        assertNotNull(user);
        assertEquals(1, user.getId());
        assertEquals("admin", user.getUsername());
        assertEquals("系统管理员", user.getName());
        assertEquals(1, user.getRole());
        assertEquals(1, user.getIsAdmin());

        EasyMock.verify(conn, pstmt, rs, meta);
    }

    @Test
    public void testGetByUsernameSQLException() throws Exception {
        Connection conn = EasyMock.createMock(Connection.class);
        PreparedStatement pstmt = EasyMock.createMock(PreparedStatement.class);

        EasyMock.expect(conn.prepareStatement(SQL)).andReturn(pstmt);
        pstmt.setObject(1, "admin");
        EasyMock.expectLastCall().once();
        EasyMock.expect(pstmt.executeQuery()).andThrow(new SQLException("db error"));

        // executeQuery 抛异常时 rs 为 null，finally 只关闭 pstmt 和 conn
        pstmt.close();
        EasyMock.expectLastCall().once();
        conn.close();
        EasyMock.expectLastCall().once();

        EasyMock.replay(conn, pstmt);
        DBUtil.setConnectionProvider(() -> conn);

        UserDao dao = new UserDao();
        assertThrows(SQLException.class, () -> dao.getByUsername("admin"));

        EasyMock.verify(conn, pstmt);
    }
}