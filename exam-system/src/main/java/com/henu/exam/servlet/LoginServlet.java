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

public class LoginServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();
    // 1. 统一使用 LogUtil 获取 Logger
    private static final Logger log = LogUtil.getLogger(LoginServlet.class);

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
                // 2. 记录失败日志（WARN级别），绝不记录密码
                log.warn("登录失败: 用户名不存在, username={}", username);
                out.write("{\"code\":400,\"msg\":\"用户名不存在\"}");
                return;
            }

            // 2. MD5比对密码
            String inputPwdMd5 = MD5Util.encrypt(password);
            if (!inputPwdMd5.equals(user.getPassword())) {
                // 记录失败日志
                log.warn("登录失败: 密码错误, username={}", username);
                out.write("{\"code\":400,\"msg\":\"密码错误\"}");
                return;
            }

            // 3. 登录成功，存入Session
            HttpSession session = request.getSession();
            session.setAttribute("loginUser", user);
            session.setMaxInactiveInterval(3600); // 1小时过期

            // 3. 记录成功日志（INFO级别）
            log.info("登录成功: username={}, role={}", username, user.getRole());

            out.write("{\"code\":200,\"msg\":\"登录成功\",\"data\":{\"username\":\""+user.getUsername()+"\",\"name\":\""+user.getName()+"\",\"role\":"+user.getRole()+",\"isAdmin\":"+user.getIsAdmin()+"}}");

        } catch (Exception e) {
            // 4. 记录系统异常详细堆栈，对外隐藏真实错误
            log.error("登录系统发生异常, username={}", username, e);
            out.write("{\"code\":500,\"msg\":\"系统繁忙，请稍后重试\"}");
        }
    }
}