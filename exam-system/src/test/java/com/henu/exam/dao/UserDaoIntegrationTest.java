package com.henu.exam.dao;

import com.henu.exam.entity.User;
import com.henu.exam.util.DBUtil;
import com.henu.exam.util.MD5Util;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class UserDaoIntegrationTest {

    private final UserDao userDao = new UserDao();

    @BeforeEach
    @AfterEach
    public void cleanup() throws SQLException {
        DBUtil.executeUpdate("delete from user where username like ?", "ut_user_%");
    }

    @Test
    public void testUserCrud() throws Exception {
        String uname = "ut_user_" + System.currentTimeMillis();

        User u = new User();
        u.setUsername(uname);
        u.setPassword(MD5Util.encrypt("123456"));
        u.setName("UT教师");
        u.setRole(2);
        u.setIsAdmin(0);

        assertEquals(1, userDao.insertUser(u));

        User loaded = userDao.getByUsername(uname);
        assertNotNull(loaded);
        Integer id = loaded.getId();
        assertEquals(2, loaded.getRole());
        assertEquals(0, loaded.getIsAdmin());
        assertNotNull(userDao.getById(id));

        assertTrue(userDao.listTeachers(uname, 0, 10)
                .stream().anyMatch(x -> x.getId().equals(id)));
        assertTrue(userDao.countTeachers(uname) >= 1);

        loaded.setName("UT教师改");
        assertEquals(1, userDao.updateTeacher(loaded));
        assertEquals("UT教师改", userDao.getById(id).getName());

        assertEquals(1, userDao.updateIsAdmin(id, 1));
        assertEquals(1, userDao.getById(id).getIsAdmin());
        assertTrue(userDao.listAdmins(uname, 0, 10)
                .stream().anyMatch(x -> x.getId().equals(id)));
        assertTrue(userDao.countAdmins(uname) >= 1);

        assertEquals(1, userDao.updatePassword(id, "newpass"));
        assertEquals(MD5Util.encrypt("newpass"), userDao.getById(id).getPassword());

        User dup = new User();
        dup.setUsername(uname);
        dup.setPassword(MD5Util.encrypt("x"));
        dup.setName("重复");
        dup.setRole(2);
        dup.setIsAdmin(0);
        assertThrows(SQLException.class, () -> userDao.insertUser(dup));

        assertEquals(1, userDao.deleteById(id));
        assertNull(userDao.getByUsername(uname));
    }
}