package com.henu.exam;

import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.StudentRow;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class TestMain {
    public static void main(String[] args) {
        // 真实的测试路径
        String basePath = "D:/data/ExamData/testdata";

        // ==========================================
        // 测试 1：读取 Excel (导入)
        // ==========================================
        System.out.println("--- 开始测试读取 Excel ---");
        String readPath = basePath + "/students_ok.xls";
        try (InputStream in = new FileInputStream(readPath)) {
            List<StudentRow> students = ExcelUtil.readStudentExcel(in);
            System.out.println("读取成功，有效学生数：" + students.size());
            for (StudentRow s : students) {
                System.out.println("学号: " + s.getStudentNo() + ", 姓名: " + s.getName() + ", 班级: " + s.getClassName());
            }
        } catch (Exception e) {
            System.out.println("读取失败，请检查路径！");
            e.printStackTrace();
        }

        // ==========================================
        // 测试 2：生成 Excel (导出)
        // ==========================================
        System.out.println("\n--- 开始测试导出 Excel ---");
        String exportPath = basePath + "/export_test.xls";

        // 造数据来测试导出
        List<String[]> exportData = new ArrayList<>();
        exportData.add(new String[]{"计科1班", "2023001", "张三", "是", "127.0.0.1", "是", "2026-11-08 10:00", "answer.zip"});
        exportData.add(new String[]{"计科2班", "2023002", "李四", "是", "127.0.0.2", "否", "", ""});

        try (OutputStream out = new FileOutputStream(exportPath)) {
            ExcelUtil.writeSubmissionExcel(out, exportData);
            System.out.println("导出成功！请去 D盘 testdata 文件夹下查看 export_test.xls");
        } catch (Exception e) {
            System.out.println("导出失败！");
            e.printStackTrace();
        }
    }
}