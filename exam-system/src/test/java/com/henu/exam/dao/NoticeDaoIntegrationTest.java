package com.henu.exam.dao;

import com.henu.exam.entity.Notice;
import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class NoticeDaoIntegrationTest {

    private final NoticeDao noticeDao = new NoticeDao();
    private static final int EXAM_ID = 9901;

    @BeforeEach
    @AfterEach
    public void cleanup() throws Exception {
        DBUtil.executeUpdate("delete from notice where exam_id = ?", EXAM_ID);
    }

    @Test
    public void testInsertGetListDelete() throws Exception {
        assertEquals(1, noticeDao.insert(EXAM_ID, 1, "UT 通知 1"));
        assertEquals(1, noticeDao.insert(EXAM_ID, 1, "UT 通知 2"));

        List<Notice> list = noticeDao.listValidByExamId(EXAM_ID, 120);
        assertEquals(2, list.size());
        Notice first = list.get(0);
        assertNotNull(first.getId());
        assertNotNull(first.getTeacherName());

        Notice byId = noticeDao.getById(first.getId());
        assertNotNull(byId);
        assertEquals(EXAM_ID, byId.getExamId());

        assertEquals(1, noticeDao.deleteById(first.getId()));
        assertNull(noticeDao.getById(first.getId()));
    }

    @Test
    public void testExpiredNoticeFiltered() throws Exception {
        assertEquals(1, noticeDao.insert(EXAM_ID, 1, "UT 过期通知"));

        List<Notice> before = noticeDao.listValidByExamId(EXAM_ID, 120);
        assertEquals(1, before.size());
        int id = before.get(0).getId();

        DBUtil.executeUpdate("update notice set create_time = DATE_SUB(NOW(), INTERVAL 3 HOUR) where id = ?", id);

        List<Notice> after = noticeDao.listValidByExamId(EXAM_ID, 120);
        assertTrue(after.stream().noneMatch(n -> n.getId() == id));
    }
}