package com.henu.exam.util;

import jakarta.servlet.http.HttpServletRequest;

// 取客户端真实 IP：优先 X-Forwarded-For，取不到再退回 getRemoteAddr
public class IpUtil {

    public static String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (usable(ip)) {
            int idx = ip.indexOf(',');
            return (idx > 0 ? ip.substring(0, idx) : ip).trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (usable(ip)) {
            return ip.trim();
        }
        ip = request.getRemoteAddr();
        // 本机 IPv6 回环统一成 127.0.0.1，否则本机测试每次 IP 都不一样
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            ip = "127.0.0.1";
        }
        return ip;
    }

    private static boolean usable(String ip) {
        return ip != null && !ip.trim().isEmpty() && !"unknown".equalsIgnoreCase(ip.trim());
    }
}