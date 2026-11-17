package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.ZipUtil;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class SubmissionService {
    private SubmissionDao submissionDao = new SubmissionDao();
    private StudentDao studentDao = new StudentDao();

    /**
     * 功能 1：打包考试答卷
     *
     * @param examId         考试ID
     * @param tempDir        打包生成的临时目录
     * @param baseUploadPath 原始答卷存放的基础路径
     * @return 打包好的 ZIP 文件
     */
    public File packAllSubmissions(Integer examId, File tempDir, String baseUploadPath) throws Exception {
        // 1. 查出所有提交记录
        List<Submission> submissions = submissionDao.listByExamId(examId);
        if (submissions.isEmpty()) {
            return null; // 无提交，直接返回
        }

        // 2. 准备临时目录
        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }

        // 3. 创建存放该场考试所有答卷的文件夹（例如：考试_1_答卷）
        File examDir = new File(tempDir, "考试_" + examId + "_答卷");
        if (!examDir.exists()) {
            examDir.mkdirs();
        }

        // 4. 遍历记录，把文件复制到按“学号_姓名”命名的文件夹下
        for (Submission sub : submissions) {
            Student student = studentDao.findById(sub.getStudentId());
            if (student == null) continue; // 如果查不到学生，跳过

            // 拼接学生专属文件夹名称，例如：2023001_张三
            String folderName = student.getStudentNo() + "_" + student.getName();
            File studentDir = new File(examDir, folderName);
            if (!studentDir.exists()) {
                studentDir.mkdirs();
            }

            // 找到原文件（使用传入的 baseUploadPath 拼装）
            File sourceFile = new File(baseUploadPath + File.separator + examId + File.separator + sub.getStudentId() + File.separator + sub.getFileName());

            if (sourceFile.exists()) {
                // 复制文件到待打包目录
                File destFile = new File(studentDir, sub.getFileName());
                Files.copy(sourceFile.toPath(), destFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } else {
                System.out.println("警告：找不到学生原始提交文件 -> " + sourceFile.getAbsolutePath());
            }
        }

        // 5. 调用 ZIP 工具打包
        File zipFile = new File(tempDir, "exam_" + examId + "_all.zip");
        ZipUtil.zipDirectory(examDir, zipFile);

        return zipFile;
    }

    /**
     * 功能 2：导出提交信息到 Excel
     *
     * @param examId 考试ID
     * @param out    输出流（Servlet 会将其传给浏览器）
     */
    public void exportSubmissionInfo(Integer examId, OutputStream out) throws Exception {
        // 1. 查所有学生名单
        List<Student> students = studentDao.listByExamId(examId);
        // 2. 查所有提交记录
        List<Submission> submissions = submissionDao.listByExamId(examId);

        // 3. 组装 ExcelUtil 需要的数据格式 (String 数组)
        List<String[]> rows = new ArrayList<>();

        // 遍历每一个学生
        for (Student stu : students) {
            // 创建一行数据，长度 8 对应 Excel 的 8 列 (班级,学号,姓名,是否登录,登录IP,是否提交,最后提交时间,文件名)
            String[] row = new String[8];
            row[0] = stu.getClassName() != null ? stu.getClassName() : "";
            row[1] = stu.getStudentNo();
            row[2] = stu.getName();

            // 默认未登录、未提交
            row[3] = "否";
            row[4] = "";
            row[5] = "否";
            row[6] = "";
            row[7] = "";

            // 去提交记录里找有没有他
            for (Submission sub : submissions) {
                if (sub.getStudentId().equals(stu.getId())) {
                    row[3] = "是"; // 提交了说明肯定登录过
                    row[4] = sub.getIpAddress() != null ? sub.getIpAddress() : "";
                    row[5] = "是";

                    // 格式化时间，去掉后面的 .0
                    String timeStr = sub.getSubmitTime() != null ? sub.getSubmitTime().toString() : "";
                    if (timeStr.contains(".")) {
                        timeStr = timeStr.substring(0, timeStr.indexOf("."));
                    }
                    row[6] = timeStr;
                    row[7] = sub.getFileName();
                    break;
                }
            }
            // 把这行数据装进大列表
            rows.add(row);
        }

        // 4. 调用 ExcelUtil 生成 Excel
        ExcelUtil.writeSubmissionExcel(out, rows);
    }
}