package com.henu.exam.util;

import java.io.*;
import java.nio.charset.Charset;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipUtil {

    /**
     * 将指定目录打包为 ZIP 文件
     * @param sourceDir 要打包的源目录（包含子文件夹和文件）
     * @param zipFile 生成的 ZIP 文件路径
     */
    public static void zipDirectory(File sourceDir, File zipFile) throws IOException {
        // 使用 UTF-8 编码创建 ZipOutputStream，解决中文文件名乱码问题
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile), Charset.forName("UTF-8"))) {
            // 从源目录的名字开始打包
            zipDir(sourceDir, sourceDir.getName(), zos);
        }
    }

    private static void zipDir(File dir, String baseName, ZipOutputStream zos) throws IOException {
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) {
                // 如果是文件夹，递归打包
                zipDir(f, baseName + "/" + f.getName(), zos);
            } else {
                // 如果是文件，创建 ZipEntry，使用流式写入（每次读 8KB），避免大文件撑爆内存
                zos.putNextEntry(new ZipEntry(baseName + "/" + f.getName()));
                try (FileInputStream fis = new FileInputStream(f)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = fis.read(buf)) != -1) {
                        zos.write(buf, 0, len);
                    }
                }
                zos.closeEntry();
            }
        }
    }
}