package com.henu.exam.service;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Student;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.StudentRow;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class StudentService {
    private StudentDao studentDao = new StudentDao();
    private ExamDao examDao = new ExamDao();

    public static class ImportResult {
        public int totalCount = 0;
        public int successCount = 0;
        public int duplicateCount = 0;
        public int invalidCount = 0;
    }

    public ImportResult importStudents(Integer examId, InputStream in) throws Exception {
        Exam exam = examDao.getById(examId);
        if (exam == null || exam.getStatus() != 0) {
            throw new BusinessException("当前考试状态不允许导入名单，名单须在开考前定稿");
        }

        ImportResult result = new ImportResult();
        List<StudentRow> rows = ExcelUtil.readStudentExcel(in);
        result.totalCount = rows.size();

        List<Student> toInsert = new ArrayList<>();
        Set<String> seenNos = new HashSet<>();

        for (StudentRow row : rows) {
            String studentNo = row.getStudentNo() != null ? row.getStudentNo().trim() : null;
            String name = row.getName() != null ? row.getName().trim() : null;

            // 组长要求：统计在这里做
            if (studentNo == null || studentNo.isEmpty() || name == null || name.isEmpty()) {
                result.invalidCount++;
                continue;
            }

            if (seenNos.contains(studentNo)) {
                result.duplicateCount++;
                continue;
            }
            seenNos.add(studentNo);

            Student exist = studentDao.findByExamIdAndNo(examId, studentNo);
            if (exist != null) {
                result.duplicateCount++;
                continue;
            }

            Student s = new Student();
            s.setExamId(examId);
            s.setStudentNo(studentNo);
            s.setName(name);
            s.setClassName(row.getClassName());
            toInsert.add(s);
        }

        if (!toInsert.isEmpty()) {
            studentDao.batchInsert(toInsert, examId);
            result.successCount = toInsert.size();
        }
        return result;
    }

    public void addSingleStudent(Student s) throws Exception {
        Student exist = studentDao.findByExamIdAndNo(s.getExamId(), s.getStudentNo());
        if (exist != null) {
            throw new BusinessException("该学号已在当前考试的名单中");
        }
        studentDao.insert(s);
    }

    public void deleteStudent(Integer id) throws Exception {
        studentDao.deleteById(id);
    }

    public List<Student> listStudents(Integer examId) throws Exception {
        return studentDao.listByExamId(examId);
    }
}