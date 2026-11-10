package com.henu.exam.servlet;

import com.henu.exam.dao.UserDao;
import com.henu.exam.entity.User;
import com.henu.exam.util.MD5Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;

public class UpdatePasswordServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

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

        String oldPassword = request.getParameter("oldPassword");
        String newPassword = request.getParameter("newPassword");

        try {
            // 2. 校验旧密码
            String oldPwdMd5 = MD5Util.encrypt(oldPassword);
            User user = userDao.getByUsername(loginUser.getUsername());
            if (!oldPwdMd5.equals(user.getPassword())) {
                out.write("{\"code\":400,\"msg\":\"旧密码错误\"}");
                return;
            }

            // 3. 更新新密码
            int rows = userDao.updatePassword(loginUser.getId(), newPassword);
            if (rows > 0) {
                // 修改成功后清除Session，要求重新登录
                session.invalidate();
                out.write("{\"code\":200,\"msg\":\"密码修改成功，请重新登录\"}");
            } else {
                out.write("{\"code\":400,\"msg\":\"密码修改失败\"}");
            }

        } catch (Exception e) {
            out.write("{\"code\":500,\"msg\":\"修改异常：" + e.getMessage() + "\"}");
        }
    }
}