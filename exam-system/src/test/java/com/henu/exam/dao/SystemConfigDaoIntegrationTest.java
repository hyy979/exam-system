package com.henu.exam.dao;

import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SystemConfigDaoIntegrationTest {

    private final SystemConfigDao dao = new SystemConfigDao();
    private static final String KEY = "ut_key";

    @BeforeEach
    @AfterEach
    public void cleanup() throws Exception {
        DBUtil.executeUpdate("delete from system_config where config_key = ?", KEY);
        dao.refresh();
    }

    @Test
    public void testGetUpdateAndCache() throws Exception {
        assertEquals(15, dao.getInt(KEY, 15));
        assertNull(dao.get(KEY));

        DBUtil.executeUpdate("insert into system_config(config_key, config_value, description) values (?,?,?)",
                KEY, "42", "UT");
        dao.refresh();
        assertEquals("42", dao.get(KEY));
        assertEquals(42, dao.getInt(KEY, 0));

        assertEquals(1, dao.update(KEY, "100"));
        assertEquals("100", dao.get(KEY));
        assertEquals(100, dao.getInt(KEY, 0));

        assertTrue(dao.getAll().containsKey(KEY));
        assertTrue(dao.listAllWithDescription().stream().anyMatch(m -> KEY.equals(m.get("configKey"))));
    }
}
