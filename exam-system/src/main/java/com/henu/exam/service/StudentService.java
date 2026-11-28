package com.henu.exam.service;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.StudentRow;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StudentService {
    private StudentDao studentDao = new StudentDao();
    // 👇 核心修改：把 ExamDao 变成成员变量
    private ExamDao examDao = new ExamDao();

    // 导入结果封装类
    public static class ImportResult {
        public int totalCount = 0;
        public int successCount = 0;
        public int duplicateCount = 0;
        public int invalidCount = 0;
    }

    // 1. 批量导入核心业务
    public ImportResult importStudents(Integer examId, InputStream in) throws Exception {
        // 👇 核心修改：这里直接用 examDao
        Exam exam = examDao.getById(examId);
        if (exam == null || exam.getStatus() != 0) {
            throw new Exception("当前考试状态不允许导入名单，名单须在开考前定稿");
        }
        ImportResult result = new ImportResult();

        // 调用你的 ExcelUtil 读取内容
        List<StudentRow> rows = ExcelUtil.readStudentExcel(in);
        result.totalCount = rows.size();

        List<Student> toInsert = new ArrayList<>();

        // P1 修复：增加内存中的 Set，用于拦截 Excel 内部的重复学号
        Set<String> seenNos = new HashSet<>();

        // 校验与去重
        for (StudentRow row : rows) {
            // 去除前后空格，防止 " 2023001 " 和 "2023001" 被认为是两个人
            String studentNo = row.getStudentNo() != null ? row.getStudentNo().trim() : null;
            String name = row.getName() != null ? row.getName().trim() : null;

            // 1. 判空校验
            if (studentNo == null || studentNo.isEmpty() || name == null || name.isEmpty()) {
                result.invalidCount++;
                continue;
            }

            // 2. Excel 内部去重（P1 核心修复）
            if (seenNos.contains(studentNo)) {
                result.duplicateCount++;
                continue;
            }
            seenNos.add(studentNo); // 记录已出现的学号

            // 3. 查数据库是否已存在
            Student exist = studentDao.findByExamIdAndNo(examId, studentNo);
            if (exist != null) {
                result.duplicateCount++;
                continue;
            }

            // 4. 组装实体
            Student s = new Student();
            s.setExamId(examId);
            s.setStudentNo(studentNo);
            s.setName(name);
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