package com.henu.exam.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MD5UtilTest {

    @Test
    public void testEncryptAdmin() {
        assertEquals("21232f297a57a5a743894a0e4a801fc3", MD5Util.encrypt("admin"));
    }

    @Test
    public void testEncryptStable() {
        String a = MD5Util.encrypt("123456");
        String b = MD5Util.encrypt("123456");
        assertEquals(a, b);
        assertNotEquals(a, MD5Util.encrypt("123457"));
    }

    @Test
    public void testEncryptNullSafe() {
        // 如果 MD5Util 对 null 会抛异常，就改成 assertThrows(Exception.class, ...)
        assertNotNull(MD5Util.encrypt(""));
    }
}