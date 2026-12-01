package com.henu.exam.util;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ExcelUtilTest {

    @TempDir
    Path tempDir; // JUnit 5 会自动创建一个临时文件夹，测完自动删，不留垃圾

    // 辅助方法：生成测试用的 Excel
    private File createExcel(String fileName, String[][] data) throws Exception {
        File file = tempDir.resolve(fileName).toFile();
        try (Workbook wb = new HSSFWorkbook(); FileOutputStream out = new FileOutputStream(file)) {
            Sheet sheet = wb.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("学号");
            header.createCell(1).setCellValue("姓名");
            header.createCell(2).setCellValue("班级");
            for (int i = 0; i < data.length; i++) {
                Row row = sheet.createRow(i + 1);
                for (int j = 0; j < data[i].length; j++) {
                    row.createCell(j).setCellValue(data[i][j]);
                }
            }
            wb.write(out);
        }
        return file;
    }

    @Test
    public void testReadNormal() throws Exception {
        File file = createExcel("normal.xls", new String[][]{{"2023001", "张三", "计科1班"}, {"2023002", "李四", "计科2班"}});
        try (InputStream in = new FileInputStream(file)) {
            List<StudentRow> list = ExcelUtil.readStudentExcel(in);
            assertEquals(2, list.size());
            assertEquals("张三", list.get(0).getName());
        }
    }

    @Test
    public void testReadEmpty() throws Exception {
        File file = createExcel("empty.xls", new String[][]{}); // 只有表头没数据
        try (InputStream in = new FileInputStream(file)) {
            List<StudentRow> list = ExcelUtil.readStudentExcel(in);
            assertTrue(list.isEmpty());
        }
    }

    @Test
    public void testReadDuplicate() throws Exception {
        File file = createExcel("dup.xls", new String[][]{{"2023001", "张三", "计科1班"}, {"2023001", "张三2", "计科2班"}});
        try (InputStream in = new FileInputStream(file)) {
            List<StudentRow> list = ExcelUtil.readStudentExcel(in);
            assertEquals(2, list.size(), "ExcelUtil 现在只负责解析，去重交给 Service，所以应返回 2 条");
        }
    }

    @Test
    public void testReadFormatError() {
        // 传一个空流或错误格式，断言会抛出异常
        assertThrows(Exception.class, () -> {
            ExcelUtil.readStudentExcel(new java.io.ByteArrayInputStream("错误内容".getBytes()));
        });
    }
}