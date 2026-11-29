package com.henu.exam.util;

import com.henu.exam.entity.User;
import jakarta.servlet.http.HttpSession;

public class AuthUtil {
    public static boolean isStaff(HttpSession session) {
        if (session == null || session.getAttribute("loginUser") == null) return false;
        User user = (User) session.getAttribute("loginUser");
        // 1是教师，2是管理员，或者is_admin为1
        return (user.getRole() != null && (user.getRole() == 1 || user.getRole() == 2))
                || (user.getIsAdmin() != null && user.getIsAdmin() == 1);
    }
}