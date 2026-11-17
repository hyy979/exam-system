package com.henu.exam.service;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.util.ZipUtil;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

public class SubmissionService {
    private SubmissionDao submissionDao = new SubmissionDao();
    private StudentDao studentDao = new StudentDao();

    /**
     * 打包考试答卷
     *
     * @param examId         考试ID
     * @param tempDir        打包生成的临时目录（用来存放中间文件和最终生成的ZIP）
     * @param baseUploadPath 原始答卷存放的基础路径（由调用者传入，比如 Servlet 或 测试类）
     * @return 打包好的 ZIP 文件对象，如果没有提交记录则返回 null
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
            // 查出学生信息获取学号、姓名
            Student student = studentDao.findById(sub.getStudentId());
            if (student == null) {
                continue; // 如果查不到学生，跳过
            }

            // 拼接学生专属文件夹名称，例如：2023001_张三
            String folderName = student.getStudentNo() + "_" + student.getName();
            File studentDir = new File(examDir, folderName);
            if (!studentDir.exists()) {
                studentDir.mkdirs();
            }

            // 找到原文件（使用传入的 baseUploadPath 拼装，不写死）
            // 假设文件结构是：baseUploadPath/examId/studentId/fileName
            File sourceFile = new File(baseUploadPath + File.separator + examId + File.separator + sub.getStudentId() + File.separator + sub.getFileName());

            if (sourceFile.exists()) {
                // 复制文件到待打包目录
                File destFile = new File(studentDir, sub.getFileName());
                Files.copy(sourceFile.toPath(), destFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } else {
                System.out.println("警告：找不到学生原始提交文件 -> " + sourceFile.getAbsolutePath());
            }
        }

        // 5. 调用你的 ZipUtil 打包 examDir 目录
        File zipFile = new File(tempDir, "exam_" + examId + "_all.zip");
        ZipUtil.zipDirectory(examDir, zipFile);

        return zipFile; // 返回压缩包，交给 Servlet 发送给浏览器
    }
}