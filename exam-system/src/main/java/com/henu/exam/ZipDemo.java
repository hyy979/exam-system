package com.henu.exam;

import com.henu.exam.util.ZipUtil;
import java.io.File;

public class ZipDemo {
    public static void main(String[] args) {
        // 1. 准备测试源目录
        // D:/data/ExamData/testdata/temp/考试1_答卷/2023001_张三/文件
        String basePath = "D:/data/ExamData/testdata/temp";
        File sourceDir = new File(basePath + "/考试1_答卷");
        File targetZip = new File(basePath + "/考试1_答卷_结果.zip");

        System.out.println("--- 开始测试 ZIP 打包 ---");

        // 检查源目录是否存在
        if (!sourceDir.exists()) {
            System.out.println("错误：源目录不存在！请先去 D 盘建好：" + sourceDir.getAbsolutePath());
            return;
        }

        try {
            // 调用打包方法
            ZipUtil.zipDirectory(sourceDir, targetZip);
            System.out.println("打包成功！");
            System.out.println("生成的文件路径：" + targetZip.getAbsolutePath());
        } catch (Exception e) {
            System.out.println("打包失败！");
            e.printStackTrace();
        }
    }
}