package com.henu.exam.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

public class ZipUtilTest {

    @TempDir
    Path tempDir;

    @Test
    public void testZipNormal() throws Exception {
        // 1. 准备正常目录
        File sourceDir = tempDir.resolve("normal_dir").toFile();
        sourceDir.mkdirs();
        try (FileWriter fw = new FileWriter(new File(sourceDir, "answer.txt"))) {
            fw.write("hello");
        }
        File zipFile = tempDir.resolve("result.zip").toFile();

        // 2. 执行打包
        ZipUtil.zipDirectory(sourceDir, zipFile);

        // 3. 验证
        assertTrue(zipFile.exists());
        assertTrue(zipFile.length() > 0);
    }

    @Test
    public void testZipEmptyDir() throws Exception {
        // 空目录打包
        File sourceDir = tempDir.resolve("empty_dir").toFile();
        sourceDir.mkdirs();
        File zipFile = tempDir.resolve("empty.zip").toFile();

        ZipUtil.zipDirectory(sourceDir, zipFile);
        assertTrue(zipFile.exists());
    }

    @Test
    public void testZipChineseFileName() throws Exception {
        // 测试中文名
        File sourceDir = tempDir.resolve("中文母文件夹").toFile();
        File subDir = new File(sourceDir, "2023001_张三");
        subDir.mkdirs();
        try (FileWriter fw = new FileWriter(new File(subDir, "答卷.txt"))) {
            fw.write("test");
        }
        File zipFile = tempDir.resolve("chinese.zip").toFile();

        ZipUtil.zipDirectory(sourceDir, zipFile);

        // 用 ZipFile 读取（默认 UTF-8），看看有没有乱码
        try (ZipFile zf = new ZipFile(zipFile, java.nio.charset.StandardCharsets.UTF_8)) {
            assertNotNull(zf.getEntry("中文母文件夹/2023001_张三/答卷.txt"));
        }
    }
}