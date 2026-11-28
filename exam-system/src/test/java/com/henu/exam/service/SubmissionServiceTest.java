package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

public class SubmissionServiceTest {

    @Test
    public void testPackAllSubmissions_NoData() throws Exception {
        SubmissionDao mockSubmissionDao = EasyMock.createMock(SubmissionDao.class);
        EasyMock.expect(mockSubmissionDao.listByExamId(1)).andReturn(new ArrayList<Submission>());
        EasyMock.replay(mockSubmissionDao);

        SubmissionService service = new SubmissionService();
        java.lang.reflect.Field field1 = SubmissionService.class.getDeclaredField("submissionDao");
        field1.setAccessible(true);
        field1.set(service, mockSubmissionDao);

        Path tempPath = Files.createTempDirectory("exam_test_no_data");
        File tempDir = tempPath.toFile();
        File fakeBaseUpload = new File("D:/fake_path");

        File result = service.packAllSubmissions(1, tempDir, fakeBaseUpload.getAbsolutePath());

        assertNull(result, "无提交记录时应该返回 null");
        EasyMock.verify(mockSubmissionDao);
        System.out.println("✅ 无数据异常场景测试通过：返回 null");
    }

    @Test
    public void testPackAllSubmissions_SuccessAndZipStructure() throws Exception {
        Path baseUploadPath = Files.createTempDirectory("exam_upload_base");
        Path studentDir = baseUploadPath.resolve("1").resolve("2023001");
        Files.createDirectories(studentDir);
        File answerFile = studentDir.resolve("answer.txt").toFile();
        try (FileWriter fw = new FileWriter(answerFile)) {
            fw.write("这是张三的答案");
        }

        Student mockStudent = new Student();
        mockStudent.setId(100);
        mockStudent.setStudentNo("2023001");
        mockStudent.setName("张三");

        Submission mockSub = new Submission();
        mockSub.setExamId(1);
        mockSub.setStudentId(100);
        mockSub.setFileName("answer.txt");

        List<Submission> mockSubmissions = Collections.singletonList(mockSub);

        SubmissionDao mockSubmissionDao = EasyMock.createMock(SubmissionDao.class);
        StudentDao mockStudentDao = EasyMock.createMock(StudentDao.class);

        EasyMock.expect(mockSubmissionDao.listByExamId(1)).andReturn(mockSubmissions);
        EasyMock.expect(mockStudentDao.findById(100)).andReturn(mockStudent);
        EasyMock.replay(mockSubmissionDao, mockStudentDao);

        SubmissionService service = new SubmissionService();
        java.lang.reflect.Field field1 = SubmissionService.class.getDeclaredField("submissionDao");
        field1.setAccessible(true);
        field1.set(service, mockSubmissionDao);

        java.lang.reflect.Field field2 = SubmissionService.class.getDeclaredField("studentDao");
        field2.setAccessible(true);
        field2.set(service, mockStudentDao);

        Path tempPath = Files.createTempDirectory("exam_test_success");
        File tempDir = tempPath.toFile();

        File zipFile = service.packAllSubmissions(1, tempDir, baseUploadPath.toString());

        assertNotNull(zipFile, "ZIP 文件应该成功生成");
        assertTrue(zipFile.exists(), "ZIP 文件应该存在");

        try (ZipFile zip = new ZipFile(zipFile)) {
            String expectedEntryName = "2023001_张三/answer.txt";
            ZipEntry entry = zip.getEntry(expectedEntryName);
            assertNotNull(entry, "ZIP 根目录下必须直接是 [学号_姓名/文件名]");
        }

        EasyMock.verify(mockSubmissionDao, mockStudentDao);
        System.out.println("✅ 打包成功场景测试通过：ZIP 内部结构严格符合要求");
    }
}