package com.henu.exam.util;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ExcelUtil {

    /**
     * 读取 Excel 并实现字段校验与去重
     */
    public static List<StudentRow> readStudentExcel(InputStream in) throws Exception {
        List<StudentRow> list = new ArrayList<>();
        Set<String> seenStudentNos = new HashSet<>(); // 用于去重

        Workbook wb = new HSSFWorkbook(in);
        Sheet sheet = wb.getSheetAt(0);

        // 从第二行开始读（i=1），跳过表头
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String no = getCellString(row.getCell(0));
            String name = getCellString(row.getCell(1));
            String cls = getCellString(row.getCell(2));

            // 1. 字段校验：如果学号或姓名为空，直接跳过这行
            if (no == null || no.trim().isEmpty() || name == null || name.trim().isEmpty()) {
                continue;
            }

            no = no.trim();
            name = name.trim();
            cls = cls == null ? "" : cls.trim();

            // 2. 重复学号去重：如果学号已经存在，跳过
            if (seenStudentNos.contains(no)) {
                System.out.println("发现重复学号，已忽略：" + no);
                continue;
            }
            seenStudentNos.add(no);

            // 3. 封装并加入列表（这就是用刚才那个纸箱的地方）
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