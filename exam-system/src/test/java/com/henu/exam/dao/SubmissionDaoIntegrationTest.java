package com.henu.exam.dao;

import com.henu.exam.entity.Submission;
import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SubmissionDaoIntegrationTest {

    private final SubmissionDao submissionDao = new SubmissionDao();
    private static final int EXAM_ID = 9902;

    @BeforeEach
    @AfterEach
    public void cleanup() throws Exception {
        DBUtil.executeUpdate("delete from submission where exam_id = ?", EXAM_ID);
    }

    @Test
    public void testInsertOrUpdateAndList() throws Exception {
        Submission sub = new Submission();
        sub.setExamId(EXAM_ID);
        sub.setStudentId(1);
        sub.setFileName("a.pdf");
        sub.setFileSize(100L);
        sub.setIpAddress("127.0.0.1");
        assertEquals(1, submissionDao.insertOrUpdate(sub));

        List<Submission> list = submissionDao.listByExamId(EXAM_ID);
        assertEquals(1, list.size());
        assertEquals("a.pdf", list.get(0).getFileName());

        Submission sub2 = new Submission();
        sub2.setExamId(EXAM_ID);
        sub2.setStudentId(1);
        sub2.setFileName("b.pdf");
        sub2.setFileSize(200L);
        sub2.setIpAddress("127.0.0.2");
        // MySQL 对 ON DUPLICATE KEY UPDATE 更新已有行时返回受影响行数 2，这里只要求操作成功
        assertTrue(submissionDao.insertOrUpdate(sub2) >= 1);

        List<Submission> list2 = submissionDao.listByExamId(EXAM_ID);
        assertEquals(1, list2.size());
        assertEquals("b.pdf", list2.get(0).getFileName());
        assertEquals(200L, list2.get(0).getFileSize());

        assertEquals(1, submissionDao.deleteByExamId(EXAM_ID));
        assertTrue(submissionDao.listByExamId(EXAM_ID).isEmpty());
    }
}
