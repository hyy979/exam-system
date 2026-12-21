package com.henu.exam.util;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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

    // 辅助方法：生成 .xlsx（OOXML，Excel 2007 及以上）测试文件
    private File createXlsx(String fileName, String[][] data) throws Exception {
        File file = tempDir.resolve(fileName).toFile();
        try (Workbook wb = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(file)) {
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
    public void testReadXlsx() throws Exception {
        File file = createXlsx("normal.xlsx", new String[][]{{"2024101", "王五", "大数据班"}, {"2024102", "赵六", "计科1班"}});
        try (InputStream in = new FileInputStream(file)) {
            List<StudentRow> list = ExcelUtil.readStudentExcel(in);
            assertEquals(2, list.size(), ".xlsx 应能被解析");
            assertEquals("2024101", list.get(0).getStudentNo());
            assertEquals("王五", list.get(0).getName());
            assertEquals("大数据班", list.get(0).getClassName());
        }
    }

    @Test
    public void testReadXlsxWithNumericCell() throws Exception {
        // 学号被 Excel 存成数字单元格时也要读得出来（教务系统导出的常见情况）
        File file = tempDir.resolve("numeric.xlsx").toFile();
        try (Workbook wb = new XSSFWorkbook(); FileOutputStream out = new FileOutputStream(file)) {
            Sheet sheet = wb.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("学号");
            header.createCell(1).setCellValue("姓名");
            header.createCell(2).setCellValue("班级");
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue(2410120216D);
            row.createCell(1).setCellValue("黄睿颖");
            row.createCell(2).setCellValue("大数据班");
            wb.write(out);
        }
        try (InputStream in = new FileInputStream(file)) {
            List<StudentRow> list = ExcelUtil.readStudentExcel(in);
            assertEquals(1, list.size());
            assertTrue(list.get(0).getStudentNo().contains("2410120216"), "数字单元格应能转成学号字符串");
        }
    }
}