package com.henu.exam.service;

import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SubmissionDao;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.Submission;
import com.henu.exam.util.ExcelUtil;
import com.henu.exam.util.LogUtil;
import com.henu.exam.util.SubmissionRow;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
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
    private static final Logger log = LogUtil.getLogger(SubmissionService.class);

    /**
     * 功能 1：打包考试答卷（包含提交记录.xls）
     */
    public File packAllSubmissions(Integer examId, File tempDir, String baseUploadPath) throws Exception {
        List<Submission> submissions = submissionDao.listByExamId(examId);

        if (!tempDir.exists()) {
            tempDir.mkdirs();
        }

        File zipFile = new File(tempDir, "exam_" + examId + "_all.zip");
        int fileCount = 0;
        int entryCount = 0;

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile), java.nio.charset.StandardCharsets.UTF_8)) {

            byte[] excelBytes = generateSubmissionExcelBytes(examId);
            if (excelBytes != null && excelBytes.length > 0) {
                zos.putNextEntry(new ZipEntry("提交记录.xls"));
                zos.write(excelBytes);
                zos.closeEntry();
                entryCount++;
            }

            // 2. 遍历打包学生文件
            for (Submission sub : submissions) {
                Student student = studentDao.findById(sub.getStudentId());
                if (student == null) continue;

                File sourceFile = new File(baseUploadPath + File.separator + examId + File.separator + student.getStudentNo() + File.separator + sub.getFileName());

                if (sourceFile.exists()) {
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
                    entryCount++;
                } else {
                    // 组长要求：文件缺失跳过并记 WARN
                    log.warn("打包时找不到学生原始提交文件, 已跳过 -> examId={}, studentNo={}, file={}", examId, student.getStudentNo(), sub.getFileName());
                }
            }
        }

        if (entryCount == 0) {
            if (zipFile.exists()) zipFile.delete();
            return null;
        }
        log.info("答卷打包完成, examId={}, 文件数={}", examId, fileCount);
        return zipFile;
    }

    /**
     * 提取公共方法：生成 Excel 字节流（供 ZIP 打包和 #39 导出接口共用）
     */
    public byte[] generateSubmissionExcelBytes(Integer examId) throws Exception {
        List<Student> students = studentDao.listByExamId(examId);
        List<Submission> submissions = submissionDao.listByExamId(examId);
        List<LoginBind> loginBinds = loginBindDao.listByExamId(examId);

        List<SubmissionRow> rows = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        for (Student stu : students) {
            SubmissionRow row = new SubmissionRow();
            row.setClassName(stu.getClassName() != null ? stu.getClassName() : "");
            row.setStudentNo(stu.getStudentNo());
            row.setName(stu.getName());

            row.setLogged(false);
            row.setIp("");
            row.setSubmitted(false);
            row.setLastSubmitTime("");
            row.setFileName("");

            // 判断登录
            for (LoginBind bind : loginBinds) {
                if (bind.getStudentId().equals(stu.getId())) {
                    row.setLogged(true);
                    row.setIp(bind.getIpAddress() != null ? bind.getIpAddress() : "");
                    break;
                }
            }

            // 判断提交
            for (Submission sub : submissions) {
                if (sub.getStudentId().equals(stu.getId())) {
                    row.setSubmitted(true);
                    row.setLastSubmitTime(sub.getSubmitTime() != null ? sdf.format(sub.getSubmitTime()) : "");
                    row.setFileName(sub.getFileName());
                    break;
                }
            }
            rows.add(row);
        }

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            ExcelUtil.writeSubmissionExcel(bos, rows);
            return bos.toByteArray();
        }
    }

    /**
     * 功能 2：直接导出提交信息到 Excel (用于 #39 接口)
     */
    public void exportSubmissionInfo(Integer examId, OutputStream out) throws Exception {
        byte[] bytes = generateSubmissionExcelBytes(examId);
        if (bytes != null) {
            out.write(bytes);
        }
    }
}