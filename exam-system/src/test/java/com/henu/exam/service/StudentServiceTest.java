package com.henu.exam.service;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.util.LogUtil;
import org.apache.logging.log4j.Logger;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class StudentServiceTest {

    // 1. 在这里声明统一的 Logger
    private static final Logger log = LogUtil.getLogger(StudentServiceTest.class);

    @Test
    public void testImportStudents_InvalidExcel() throws Exception {
        StudentService service = new StudentService();

        // 1. 核心：伪造 ExamDao，防止去连真实数据库
        ExamDao mockExamDao = EasyMock.createMock(ExamDao.class);
        Exam mockExam = new Exam();
        mockExam.setStatus(0);
        EasyMock.expect(mockExamDao.getById(1)).andReturn(mockExam);
        EasyMock.replay(mockExamDao);

        java.lang.reflect.Field examField = StudentService.class.getDeclaredField("examDao");
        examField.setAccessible(true);
        examField.set(service, mockExamDao);

        // 2. 加一行日志
        log.info("测试日志输出：开始测试坏文件导入拦截...");

        InputStream badStream = new ByteArrayInputStream("这不是一个Excel文件".getBytes());
        assertThrows(Exception.class, () -> {
            service.importStudents(1, badStream);
        });

        log.info("✅ 异常场景测试通过：坏文件被成功拦截");
    }

    @Test
    public void testImportStudents_DuplicatesAndInvalid() throws Exception {
        // 1. 准备假 Excel
        byte[] excelBytes;
        try (Workbook wb = new HSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("学号");
            header.createCell(1).setCellValue("姓名");
            header.createCell(2).setCellValue("班级");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("2023001"); r1.createCell(1).setCellValue("张三"); r1.createCell(2).setCellValue("计科1班");
            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("2023001"); r2.createCell(1).setCellValue("张三副本"); r2.createCell(2).setCellValue("计科1班");
            Row r3 = sheet.createRow(3);
            r3.createCell(0).setCellValue("2023002"); r3.createCell(1).setCellValue("李四"); r3.createCell(2).setCellValue("计科2班");
            Row r4 = sheet.createRow(4);
            r4.createCell(0).setCellValue("2023004"); r4.createCell(1).setCellValue(""); r4.createCell(2).setCellValue("计科4班");
            Row r5 = sheet.createRow(5);
            r5.createCell(0).setCellValue("2023003"); r5.createCell(1).setCellValue("王五"); r5.createCell(2).setCellValue("计科3班");

            wb.write(bos);
            excelBytes = bos.toByteArray();
        }
        InputStream inputStream = new ByteArrayInputStream(excelBytes);

        // 2. Mock 所有 DAO
        StudentDao mockDao = EasyMock.createMock(StudentDao.class);
        ExamDao mockExamDao = EasyMock.createMock(ExamDao.class);

        Exam mockExam = new Exam();
        mockExam.setStatus(0); // 允许导入
        EasyMock.expect(mockExamDao.getById(1)).andReturn(mockExam);

        EasyMock.expect(mockDao.findByExamIdAndNo(1, "2023001")).andReturn(null);
        EasyMock.expect(mockDao.findByExamIdAndNo(1, "2023002")).andReturn(new Student());
        EasyMock.expect(mockDao.findByExamIdAndNo(1, "2023003")).andReturn(null);
        mockDao.batchInsert(EasyMock.anyObject(List.class), EasyMock.eq(1));
        EasyMock.expectLastCall().once();

        EasyMock.replay(mockDao, mockExamDao);

        // 3. 注入 Service
        StudentService service = new StudentService();
        java.lang.reflect.Field examField = StudentService.class.getDeclaredField("examDao");
        examField.setAccessible(true);
        examField.set(service, mockExamDao);

        java.lang.reflect.Field field = StudentService.class.getDeclaredField("studentDao");
        field.setAccessible(true);
        field.set(service, mockDao);

        // 4. 加日志：测试开始
        log.info("测试日志输出：开始测试重复与非法数据导入，共 5 行数据...");

        // 5. 执行测试
        StudentService.ImportResult result = service.importStudents(1, inputStream);

        // 6. 打印测试统计结果
        log.debug("测试统计结果: success={}, duplicate={}, invalid={}",
                result.successCount, result.duplicateCount, result.invalidCount);

        // 7. 核心断言
        assertEquals(5, result.totalCount, "总行数应为 5（ExcelUtil 返回全部行）");
        assertEquals(2, result.successCount, "成功导入应为 2 条（张三、王五）");
        assertEquals(2, result.duplicateCount, "重复应跳过 2 条（内部重复1条，库内重复1条）");
        assertEquals(1, result.invalidCount, "非法数据应为 1 条（由 Service 统计）");

        EasyMock.verify(mockDao, mockExamDao);
        log.info("✅ 核心业务测试通过：内部重复、DB重复、非法数据完美覆盖！");
    }
}