package com.henu.exam.service;

import com.henu.exam.dao.LoginBindDao;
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
        File result = service.packAllSubmissions(1, tempDir, ""); // 既然没数据，传空字符串就行，根本用不到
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
        mockStudent.setClassName("计科1班");

        Submission mockSub = new Submission();
        mockSub.setExamId(1);
        mockSub.setStudentId(100);
        mockSub.setFileName("answer.txt");

        List<Submission> mockSubmissions = Collections.singletonList(mockSub);

        SubmissionDao mockSubmissionDao = EasyMock.createMock(SubmissionDao.class);
        StudentDao mockStudentDao = EasyMock.createMock(StudentDao.class);
        // 1. 新增 Mock 的 LoginBindDao
        LoginBindDao mockLoginBindDao = EasyMock.createMock(LoginBindDao.class);

        // 2. 补全所有被调用的剧本
        EasyMock.expect(mockSubmissionDao.listByExamId(1)).andReturn(mockSubmissions).anyTimes();
        EasyMock.expect(mockStudentDao.findById(100)).andReturn(mockStudent).anyTimes();
        // 打包和生成 Excel 都会调用 listByExamId
        EasyMock.expect(mockStudentDao.listByExamId(1)).andReturn(Collections.singletonList(mockStudent)).anyTimes();
        EasyMock.expect(mockLoginBindDao.listByExamId(1)).andReturn(new ArrayList<>()).anyTimes();

        EasyMock.replay(mockSubmissionDao, mockStudentDao, mockLoginBindDao);

        SubmissionService service = new SubmissionService();
        java.lang.reflect.Field field1 = SubmissionService.class.getDeclaredField("submissionDao");
        field1.setAccessible(true);
        field1.set(service, mockSubmissionDao);

        java.lang.reflect.Field field2 = SubmissionService.class.getDeclaredField("studentDao");
        field2.setAccessible(true);
        field2.set(service, mockStudentDao);

        // 3. 把 Mock 的 LoginBindDao 注入进去
        java.lang.reflect.Field field3 = SubmissionService.class.getDeclaredField("loginBindDao");
        field3.setAccessible(true);
        field3.set(service, mockLoginBindDao);

        Path tempPath = Files.createTempDirectory("exam_test_success");
        File tempDir = tempPath.toFile();

        File zipFile = service.packAllSubmissions(1, tempDir, baseUploadPath.toString());

        assertNotNull(zipFile, "ZIP 文件应该成功生成");
        assertTrue(zipFile.exists(), "ZIP 文件应该存在");

        try (ZipFile zip = new ZipFile(zipFile)) {
            // 4. 验证 ZIP 里面不仅有文件，还有 Excel
            assertNotNull(zip.getEntry("提交记录.xls"), "ZIP 根目录必须包含 提交记录.xls");
            String expectedEntryName = "2023001_张三/answer.txt";
            ZipEntry entry = zip.getEntry(expectedEntryName);
            assertNotNull(entry, "ZIP 根目录下必须直接是 [学号_姓名/文件名]");
        }

        EasyMock.verify(mockSubmissionDao, mockStudentDao, mockLoginBindDao);
        System.out.println("✅ 打包成功场景测试通过：ZIP 内部包含 Excel 且结构严格符合要求");
    }
}