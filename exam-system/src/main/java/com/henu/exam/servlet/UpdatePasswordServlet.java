package com.henu.exam.servlet;

import com.henu.exam.dao.UserDao;
import com.henu.exam.entity.User;
import com.henu.exam.util.LogUtil;
import com.henu.exam.util.MD5Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.PrintWriter;

public class UpdatePasswordServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();
    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(UpdatePasswordServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // 1. 校验登录状态
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loginUser") == null) {
            out.write("{\"code\":401,\"msg\":\"未登录，请先登录\"}");
            return;
        }
        User loginUser = (User) session.getAttribute("loginUser");
        String username = loginUser.getUsername(); // 提取用户名方便后面记日志

        // 学生账号没有密码字段，仅教师与管理员支持修改密码
        if (loginUser.getId() == null || loginUser.getRole() == null || loginUser.getRole() == 3) {
            out.write("{\"code\":400,\"msg\":\"当前账号不支持修改密码\"}");
            return;
        }

        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");

        try {
            // 2. 校验旧密码
            String oldPwdMd5 = MD5Util.encrypt(oldPassword);
            User user = userDao.getByUsername(username);
            if (!oldPwdMd5.equals(user.getPassword())) {
                // 记录失败日志，绝不记录密码
                log.warn("修改密码失败: 旧密码错误, username={}", username);
                out.write("{\"code\":400,\"msg\":\"旧密码错误\"}");
                return;
            }

            // 3. 更新新密码
            int rows = userDao.updatePassword(loginUser.getId(), newPassword);
            if (rows > 0) {
                // 修改成功后清除Session，要求重新登录
                session.invalidate();
                // 记录成功日志
                log.info("修改密码成功, username={}", username);
                out.write("{\"code\":200,\"msg\":\"密码修改成功，请重新登录\"}");
            } else {
                log.warn("修改密码失败: 数据库更新返回0, username={}", username);
                out.write("{\"code\":400,\"msg\":\"密码修改失败\"}");
            }

        } catch (Exception e) {
            // 4. 替换 e.getMessage() 暴露，改为记录日志 + 统一兜底文案
            log.error("修改密码发生系统异常, username={}", username, e);
            out.write("{\"code\":500,\"msg\":\"系统繁忙，请稍后重试\"}");
        }
    }
}