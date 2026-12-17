package com.henu.exam.dao;

import com.henu.exam.entity.LoginBind;
import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LoginBindDaoIntegrationTest {

    private final LoginBindDao loginBindDao = new LoginBindDao();
    private static final int EXAM_ID = 9904;

    @BeforeEach
    @AfterEach
    public void cleanup() throws Exception {
        DBUtil.executeUpdate("delete from login_bind where exam_id = ?", EXAM_ID);
    }

    @Test
    public void testBindLifecycle() throws Exception {
        assertEquals(1, loginBindDao.insert(EXAM_ID, 1, "127.0.0.1"));

        LoginBind byStu = loginBindDao.findByExamAndStudent(EXAM_ID, 1);
        assertNotNull(byStu);
        assertEquals("127.0.0.1", byStu.getIpAddress());

        LoginBind byIp = loginBindDao.findByExamAndIp(EXAM_ID, "127.0.0.1");
        assertNotNull(byIp);
        assertEquals(1, byIp.getStudentId());

        List<LoginBind> list = loginBindDao.listByExamId(EXAM_ID);
        assertEquals(1, list.size());

        assertEquals(1, loginBindDao.updateLoginTime(byStu.getId()));
        assertEquals(1, loginBindDao.deleteByExamId(EXAM_ID));
        assertTrue(loginBindDao.listByExamId(EXAM_ID).isEmpty());
    }
}