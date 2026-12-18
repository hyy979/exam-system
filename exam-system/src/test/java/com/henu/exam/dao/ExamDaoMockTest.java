package com.henu.exam.dao;

import com.henu.exam.entity.Exam;
import com.henu.exam.util.DBUtil;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.*;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;

public class ExamDaoMockTest {

    @AfterEach
    public void tearDown() {
        DBUtil.clearConnectionProvider();
    }

    @Test
    public void testGetByIdSQLException() throws Exception {
        Connection conn = EasyMock.createMock(Connection.class);
        PreparedStatement pstmt = EasyMock.createMock(PreparedStatement.class);

        EasyMock.expect(conn.prepareStatement(EasyMock.anyString())).andReturn(pstmt);
        pstmt.setInt(1, 1);
        EasyMock.expectLastCall().once();
        EasyMock.expect(pstmt.executeQuery()).andThrow(new SQLException("db error"));
        pstmt.close();
        EasyMock.expectLastCall().once();
        conn.close();
        EasyMock.expectLastCall().once();

        EasyMock.replay(conn, pstmt);
        DBUtil.setConnectionProvider(() -> conn);

        assertThrows(SQLException.class, () -> new ExamDao().getById(1));
        EasyMock.verify(conn, pstmt);
    }

    @Test
    public void testInsertSQLException() throws Exception {
        Connection conn = EasyMock.createMock(Connection.class);
        PreparedStatement pstmt = EasyMock.createMock(PreparedStatement.class);

        EasyMock.expect(conn.prepareStatement(EasyMock.anyString(), EasyMock.eq(Statement.RETURN_GENERATED_KEYS)))
                .andReturn(pstmt);
        pstmt.setString(EasyMock.eq(1), EasyMock.anyString());
        EasyMock.expectLastCall().once();
        pstmt.setObject(EasyMock.eq(2), EasyMock.anyObject());
        EasyMock.expectLastCall().once();
        pstmt.setInt(3, 0);
        EasyMock.expectLastCall().once();
        pstmt.setObject(EasyMock.eq(4), EasyMock.anyObject());
        EasyMock.expectLastCall().once();
        pstmt.setInt(5, 0);
        EasyMock.expectLastCall().once();
        pstmt.setInt(6, 1);
        EasyMock.expectLastCall().once();
        pstmt.setString(EasyMock.eq(7), EasyMock.anyString());
        EasyMock.expectLastCall().once();
        pstmt.setObject(EasyMock.eq(8), EasyMock.anyObject());
        EasyMock.expectLastCall().once();
        EasyMock.expect(pstmt.executeUpdate()).andThrow(new SQLException("insert error"));
        pstmt.close();
        EasyMock.expectLastCall().once();
        conn.close();
        EasyMock.expectLastCall().once();

        EasyMock.replay(conn, pstmt);
        DBUtil.setConnectionProvider(() -> conn);

        Exam exam = new Exam();
        exam.setName("x");
        exam.setStartTime(LocalDateTime.now());
        exam.setAutoStart(0);
        exam.setDuration(60);
        exam.setCreatorId(1);
        exam.setDescription("d");

        assertThrows(SQLException.class, () -> new ExamDao().insert(exam));
    }
}