package com.henu.exam.dao;

import com.henu.exam.entity.Exam;
import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class ExamDaoIntegrationTest {

    private final ExamDao examDao = new ExamDao();
    private List<Map<String, Object>> runningBackup;

    @BeforeEach
    public void setUp() throws Exception {
        // 暂存已有进行中考试，避免 getCurrentRunning 干扰
        runningBackup = DBUtil.queryList("select id from exam where status = 1");
        DBUtil.executeUpdate("update exam set status = 0 where status = 1");
    }

    @AfterEach
    public void tearDown() throws Exception {
        DBUtil.executeUpdate("delete from exam where name like 'UT_%'");
        if (runningBackup != null) {
            for (Map<String, Object> m : runningBackup) {
                DBUtil.executeUpdate("update exam set status = 1 where id = ?", m.get("id"));
            }
        }
    }

    private Exam newExam(String suffix) {
        Exam e = new Exam();
        e.setName("UT_考试_" + suffix + "_" + System.currentTimeMillis());
        e.setStartTime(LocalDateTime.now().plusMinutes(5));
        e.setAutoStart(0);
        e.setDuration(60);
        e.setDescription("单元测试");
        e.setCreatorId(1);
        return e;
    }

    @Test
    public void testExamStateFlow() throws Exception {
        Exam exam = newExam("flow");
        int id = examDao.insert(exam);
        assertTrue(id > 0);

        Exam loaded = examDao.getById(id);
        assertNotNull(loaded);
        assertEquals(0, loaded.getStatus());
        assertEquals(exam.getName(), loaded.getName());

        loaded.setName(exam.getName() + "_改");
        loaded.setDuration(90);
        assertEquals(1, examDao.updateBasicInfo(loaded));

        assertEquals(1, examDao.startExam(id));
        assertEquals(1, examDao.getById(id).getStatus());

        loaded.setName("UT_不允许修改");
        assertEquals(0, examDao.updateBasicInfo(loaded));

        assertEquals(1, examDao.updatePaperFile(id, "paper.pdf"));
        assertEquals("paper.pdf", examDao.getById(id).getPaperFile());
        assertEquals(1, examDao.updatePaperDownloaded(id));
        assertEquals(1, examDao.getById(id).getPaperDownloaded());

        assertEquals(1, examDao.endExam(id));
        assertEquals(2, examDao.getById(id).getStatus());

        assertEquals(1, examDao.markCleaned(id));
        assertEquals(3, examDao.getById(id).getStatus());

        // 已清理（status=3）允许物理删除
        assertEquals(1, examDao.deleteById(id));
        assertNull(examDao.getById(id));
    }

    @Test
    public void testCurrentRunning() throws Exception {
        Exam exam = newExam("running");
        int id = examDao.insert(exam);
        assertEquals(1, examDao.startExam(id));

        Exam running = examDao.getCurrentRunning();
        assertNotNull(running);
        assertEquals(id, running.getId());
    }

    @Test
    public void testDeleteOnlyNotStarted() throws Exception {
        Exam exam = newExam("delete");
        int id = examDao.insert(exam);
        assertEquals(1, examDao.deleteById(id));
        assertNull(examDao.getById(id));

        Exam exam2 = newExam("delete2");
        int id2 = examDao.insert(exam2);
        assertEquals(1, examDao.startExam(id2));
        assertEquals(0, examDao.deleteById(id2));
    }

    @Test
    public void testListByStatusAndCreator() throws Exception {
        Exam exam = newExam("list");
        int id = examDao.insert(exam);

        List<Exam> byStatus = examDao.listByStatus(0);
        assertTrue(byStatus.stream().anyMatch(e -> id == e.getId()));
        assertTrue(examDao.countByCreatorId(1) >= 1);
        List<Exam> all = examDao.listAll();
        assertTrue(all.stream().anyMatch(e -> id == e.getId()));
    }
}