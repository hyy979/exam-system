package com.henu.exam.servlet;

import com.henu.exam.entity.User;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.PrintWriter;

public class LogoutServlet extends HttpServlet {

    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(LogoutServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // 清除Session
        HttpSession session = request.getSession(false);
        if (session != null) {
            // 2. 在销毁 session 前，抓取一下当前用户，方便记日志
            User user = (User) session.getAttribute("loginUser");
            String username = user != null ? user.getUsername() : "未知用户";

            session.invalidate();

            // 3. 记录注销成功日志 (INFO)
            log.info("注销成功: 用户已退出登录, username={}", username);
        }

        out.write("{\"code\":200,\"msg\":\"注销成功\"}");
    }
}