package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Student;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.StudentRow;

import java.io.InputStream;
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

    // 1. 批量导入核心业务
    public ImportResult importStudents(Integer examId, InputStream in) throws Exception {
        ImportResult result = new ImportResult();

        // 调用你的 ExcelUtil 读取内容
        List<StudentRow> rows = ExcelUtil.readStudentExcel(in);
        result.totalCount = rows.size();

        List<Student> toInsert = new ArrayList<>();

        // 校验与去重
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

        // 批量入库
        if (!toInsert.isEmpty()) {
            studentDao.batchInsert(toInsert, examId);
            result.successCount = toInsert.size();
        }
        return result;
    }

    // ================= 以下为 Issue #20 补全的增删改查接口 =================

    // 2. 手工单个添加学生
    public void addSingleStudent(Student s) throws Exception {
        // 先查重，防止多次插入同一个学号
        Student exist = studentDao.findByExamIdAndNo(s.getExamId(), s.getStudentNo());
        if (exist != null) {
            throw new Exception("该学号已在当前考试的名单中");
        }
        studentDao.insert(s);
    }

    // 3. 手工删除单个学生
    public void deleteStudent(Integer id) throws Exception {
        studentDao.deleteById(id);
    }

    // 4. 查询某场考试的所有学生名单（用于前端展示）
    public List<Student> listStudents(Integer examId) throws Exception {
        return studentDao.listByExamId(examId);
    }
}