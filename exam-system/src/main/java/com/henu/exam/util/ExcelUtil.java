package com.henu.exam.util;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class ExcelUtil {

    /**
     * 读取 Excel（纯解析，不校验、不去重，全部交给 Service 处理统计）
     * 用 WorkbookFactory 按文件头自动识别 .xls（HSSF）与 .xlsx（XSSF）
     */
    public static List<StudentRow> readStudentExcel(InputStream in) throws Exception {
        List<StudentRow> list = new ArrayList<>();
        Workbook wb = WorkbookFactory.create(in);
        Sheet sheet = wb.getSheetAt(0);

        // 从第二行开始读（i=1），跳过表头
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String no = getCellString(row.getCell(0));
            String name = getCellString(row.getCell(1));
            String cls = getCellString(row.getCell(2));

            // 直接封装并加入列表，哪怕它是空的或者是重复的
            StudentRow sr = new StudentRow();
            sr.setStudentNo(no);
            sr.setName(name);
            sr.setClassName(cls);
            list.add(sr);
        }
        wb.close();
        return list;
    }


    // 导出提交信息 (适配 SubmissionRow 对象)
    public static void writeSubmissionExcel(OutputStream out, List<SubmissionRow> rows) throws Exception {
        Workbook wb = new HSSFWorkbook();
        Sheet sheet = wb.createSheet("提交信息");

        // 写表头
        Row header = sheet.createRow(0);
        String[] cols = {"班级", "学号", "姓名", "是否已登录", "登录IP", "是否已提交", "最后提交时间", "提交文件名"};
        for (int i = 0; i < cols.length; i++) {
            header.createCell(i).setCellValue(cols[i]);
        }

        // 写数据
        int r = 1;
        for (SubmissionRow rowData : rows) {
            Row rr = sheet.createRow(r++);
            rr.createCell(0).setCellValue(rowData.getClassName());
            rr.createCell(1).setCellValue(rowData.getStudentNo());
            rr.createCell(2).setCellValue(rowData.getName());
            rr.createCell(3).setCellValue(rowData.isLogged() ? "是" : "否");
            rr.createCell(4).setCellValue(rowData.getIp());
            rr.createCell(5).setCellValue(rowData.isSubmitted() ? "是" : "否");
            rr.createCell(6).setCellValue(rowData.getLastSubmitTime());
            rr.createCell(7).setCellValue(rowData.getFileName());
        }
        wb.write(out);
        wb.close();
    }

    private static String getCellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        org.apache.poi.ss.usermodel.DataFormatter formatter = new org.apache.poi.ss.usermodel.DataFormatter();
        return formatter.formatCellValue(cell);
    }
}