package com.henu.exam.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;

public class LoginFilter implements Filter {

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        // 获取请求路径
        String uri = request.getRequestURI();

        // 放行登录接口、注销接口（注销本身不需要鉴权）
        if (uri.contains("/api/login") || uri.contains("/api/logout")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 校验登录状态
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("loginUser") == null) {
            response.setContentType("application/json;charset=UTF-8");
            PrintWriter out = response.getWriter();
            out.write("{\"code\":401,\"msg\":\"未登录，请先登录\"}");
            return;
        }

        // 已登录，放行
        filterChain.doFilter(request, response);
    }
}