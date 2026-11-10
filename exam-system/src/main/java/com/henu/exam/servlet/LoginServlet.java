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

public class LoginServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        try {
            // 1. 查询用户
            User user = userDao.getByUsername(username);
            if (user == null) {
                out.write("{\"code\":400,\"msg\":\"用户名不存在\"}");
                return;
            }

            // 2. MD5比对密码
            String inputPwdMd5 = MD5Util.encrypt(password);
            if (!inputPwdMd5.equals(user.getPassword())) {
                out.write("{\"code\":400,\"msg\":\"密码错误\"}");
                return;
            }

            // 3. 登录成功，存入Session
            HttpSession session = request.getSession();
            session.setAttribute("loginUser", user);
            session.setMaxInactiveInterval(3600); // 1小时过期

            out.write("{\"code\":200,\"msg\":\"登录成功\",\"data\":{\"id\":" + user.getId() +
                    ",\"username\":\"" + user.getUsername() +
                    "\",\"name\":\"" + user.getName() +
                    "\",\"role\":" + user.getRole() + "}}");

        } catch (Exception e) {
            out.write("{\"code\":500,\"msg\":\"登录异常：" + e.getMessage() + "\"}");
        }
    }
}