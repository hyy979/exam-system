package com.henu.exam.service;

import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.SubmissionRow;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class SubmissionService {
    private SubmissionDao submissionDao = new SubmissionDao();
    private StudentDao studentDao = new StudentDao();
    private LoginBindDao loginBindDao = new LoginBindDao();

    /**
     * 功能 1：打包考试答卷
     * 采用流式打包，不落中间目录，完美解决组长 P1 临时文件堆积问题
     */
    public File packAllSubmissions(Integer examId, File tempDir, String baseUploadPath) throws Exception {
        List<Submission> submissions = submissionDao.listByExamId(examId);
        if (submissions.isEmpty()) {
            return null;
        }

        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }

        // 生成的最终 ZIP 文件
        File zipFile = new File(tempDir, "exam_" + examId + "_all.zip");
        // 采用 UTF-8 编码，防止中文乱码
        int fileCount = 0;
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile), java.nio.charset.StandardCharsets.UTF_8)) {
            for (Submission sub : submissions) {
                Student student = studentDao.findById(sub.getStudentId());
                if (student == null) continue;

                // P0 修复：路径口径统一改为 {examId}/{学号}
                File sourceFile = new File(baseUploadPath + File.separator + examId + File.separator + student.getStudentNo() + File.separator + sub.getFileName());

                if (sourceFile.exists()) {
                    // P0 修复：根目录直接是 学号_姓名，不要外层考试文件夹
                    String entryName = student.getStudentNo() + "_" + student.getName() + "/" + sub.getFileName();
                    zos.putNextEntry(new ZipEntry(entryName));

                    try (FileInputStream fis = new FileInputStream(sourceFile)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = fis.read(buffer)) != -1) {
                            zos.write(buffer, 0, len);
                        }
                    }
                    zos.closeEntry();
                    fileCount++;
                } else {
                    System.out.println("警告：找不到学生原始提交文件 -> " + sourceFile.getAbsolutePath());
                }
            }
        }
        if (fileCount == 0) {
            if (zipFile.exists()) zipFile.delete(); // 删掉空文件
            return null; // 返回 null，Servlet 会接住并提示 404
        }
        return zipFile;
    }

    /**
     * 功能 2：导出提交信息到 Excel
     */
    public void exportSubmissionInfo(Integer examId, OutputStream out) throws Exception {
        List<Student> students = studentDao.listByExamId(examId);
        List<Submission> submissions = submissionDao.listByExamId(examId);
        // P1 修复：查询登录绑定表，用于判断是否登录
        List<LoginBind> loginBinds = loginBindDao.listByExamId(examId);

        List<SubmissionRow> rows = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"); // P1 修复：时间格式

        for (Student stu : students) {
            SubmissionRow row = new SubmissionRow();
            row.setClassName(stu.getClassName() != null ? stu.getClassName() : "");
            row.setStudentNo(stu.getStudentNo());
            row.setName(stu.getName());

            // 默认未登录、未提交
            row.setLogged(false);
            row.setIp("");
            row.setSubmitted(false);
            row.setLastSubmitTime("");
            row.setFileName("");

            // 1. 判断是否登录（查 login_bind 表）
            for (LoginBind bind : loginBinds) {
                if (bind.getStudentId().equals(stu.getId())) {
                    row.setLogged(true);
                    row.setIp(bind.getIpAddress() != null ? bind.getIpAddress() : "");
                    break;
                }
            }

            // 2. 判断是否提交
            for (Submission sub : submissions) {
                if (sub.getStudentId().equals(stu.getId())) {
                    row.setSubmitted(true);
                    // P1 修复：使用 SimpleDateFormat
                    String timeStr = sub.getSubmitTime() != null ? sdf.format(sub.getSubmitTime()) : "";
                    row.setLastSubmitTime(timeStr);
                    row.setFileName(sub.getFileName());
                    break;
                }
            }
            rows.add(row);
        }

        // 注意：这里调用 ExcelUtil 导出
        ExcelUtil.writeSubmissionExcel(out, rows);
    }
}