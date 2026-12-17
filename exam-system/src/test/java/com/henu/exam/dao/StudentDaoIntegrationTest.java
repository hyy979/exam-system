package com.henu.exam.dao;

import com.henu.exam.entity.Student;
import com.henu.exam.util.DBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class StudentDaoIntegrationTest {

    private final StudentDao studentDao = new StudentDao();
    private static final int EXAM_ID = 9903;

    @BeforeEach
    @AfterEach
    public void cleanup() throws Exception {
        DBUtil.executeUpdate("delete from student where exam_id = ?", EXAM_ID);
    }

    @Test
    public void testInsertFindBatchDelete() throws Exception {
        Student s = new Student();
        s.setExamId(EXAM_ID);
        s.setStudentNo("UT001");
        s.setName("张一");
        s.setClassName("计科1班");
        assertEquals(1, studentDao.insert(s));

        Student found = studentDao.findByExamIdAndNo(EXAM_ID, "UT001");
        assertNotNull(found);
        assertEquals("张一", found.getName());
        assertNotNull(studentDao.findById(found.getId()));

        Student s2 = new Student();
        s2.setExamId(EXAM_ID);
        s2.setStudentNo("UT002");
        s2.setName("张二");
        s2.setClassName("计科2班");

        Student s3 = new Student();
        s3.setExamId(EXAM_ID);
        s3.setStudentNo("UT003");
        s3.setName("张三");
        s3.setClassName("计科3班");

        studentDao.batchInsert(Arrays.asList(s2, s3), EXAM_ID);

        List<Student> list = studentDao.listByExamId(EXAM_ID);
        assertEquals(3, list.size());

        assertEquals(1, studentDao.deleteById(found.getId()));
        assertEquals(2, studentDao.listByExamId(EXAM_ID).size());

        assertEquals(2, studentDao.deleteByExamId(EXAM_ID));
        assertTrue(studentDao.listByExamId(EXAM_ID).isEmpty());
    }
}
