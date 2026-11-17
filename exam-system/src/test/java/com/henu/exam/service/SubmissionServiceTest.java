package com.henu.exam.service;

import org.junit.jupiter.api.Test;
import java.io.File;

public class SubmissionServiceTest {

    @Test
    public void testPackAllSubmissions() {
        try {
            SubmissionService service = new SubmissionService();

            // 你的本地测试路径
            String myBasePath = "D:/data/ExamData/testdata/exam_upload";
            File tempDir = new File("D:/data/ExamData/testdata/temp_zip");

            System.out.println("开始打包测试...");
            File zipFile = service.packAllSubmissions(1, tempDir, myBasePath);

            if (zipFile != null) {
                System.out.println("打包成功！文件在：" + zipFile.getAbsolutePath());
            } else {
                System.out.println("该考试没有提交记录，无法打包。");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}