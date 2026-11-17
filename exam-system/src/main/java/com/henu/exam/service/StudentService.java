package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Student;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.StudentRow;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StudentService {
    private StudentDao studentDao = new StudentDao();

    // 导入结果封装类
    public static class ImportResult {
        public int totalCount = 0;
        public int successCount = 0;
        public int duplicateCount = 0;
        public int invalidCount = 0;
    }

    // 批量导入核心业务
    public ImportResult importStudents(Integer examId, InputStream in) throws Exception {
        ImportResult result = new ImportResult();

        // 1. 调用你的 ExcelUtil 读取内容
        List<StudentRow> rows = ExcelUtil.readStudentExcel(in);
        result.totalCount = rows.size();

        List<Student> toInsert = new ArrayList<>();

        // 2. 校验与去重
        for (StudentRow row : rows) {
            // 假设 ExcelUtil 已经去掉了空行，这里再校验一次
            if (row.getStudentNo() == null || row.getName() == null) {
                result.invalidCount++;
                continue;
            }

            // 查数据库是否已存在
            Student exist = studentDao.findByExamIdAndNo(examId, row.getStudentNo());
            if (exist != null) {
                result.duplicateCount++;
                continue;
            }

            // 组装实体
            Student s = new Student();
            s.setExamId(examId);
            s.setStudentNo(row.getStudentNo());
            s.setName(row.getName());
            s.setClassName(row.getClassName());
            toInsert.add(s);
        }

        // 3. 批量入库
        if (!toInsert.isEmpty()) {
            studentDao.batchInsert(toInsert, examId);
            result.successCount = toInsert.size();
        }
        return result;
    }
}