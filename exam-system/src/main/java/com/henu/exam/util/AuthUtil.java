package com.henu.exam.util;

import com.henu.exam.entity.User;
import jakarta.servlet.http.HttpSession;

public class AuthUtil {
    // 根据 #51 定稿：1是管理员，2是教师，3是学生。
    // staff = 教师(2) 或 管理员(is_admin==1)
    public static boolean isStaff(HttpSession session) {
        if (session == null) return false;
        User user = (User) session.getAttribute("loginUser");
        if (user == null) return false;

        Integer role = user.getRole();
        Integer isAdmin = user.getIsAdmin();
        return (role != null && role == 2) || (isAdmin != null && isAdmin == 1);
    }

    // 仅管理员：role==1 或 is_admin==1（#51 口径）
    public static boolean isAdmin(HttpSession session) {
        if (session == null) return false;
        User user = (User) session.getAttribute("loginUser");
        if (user == null) return false;
        Integer role = user.getRole();
        Integer isAdmin = user.getIsAdmin();
        return (role != null && role == 1) || (isAdmin != null && isAdmin == 1);
    }

}