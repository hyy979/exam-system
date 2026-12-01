package com.henu.exam.filter;

import com.henu.exam.entity.User;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class LoginFilter implements Filter {

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain filterChain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;
        String uri = request.getRequestURI();

        // 非接口请求（jsp、css、js、图片）一律放行，本过滤器只管 /api/
        if (!uri.contains("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 公开接口：登录、注销、学生登录
        if (uri.contains("/api/login") || uri.contains("/api/logout") || uri.contains("/api/student/login")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 登录态校验
        HttpSession session = request.getSession(false);
        User loginUser = (session == null) ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            writeJson(response, 401, "未登录，请先登录");
            return;
        }

        Integer role = loginUser.getRole();
        Integer isAdmin = loginUser.getIsAdmin();
        boolean isStaff = (role != null && role == 2) || (isAdmin != null && isAdmin == 1);

        // 学生接口：只允许 role=3
        if (uri.contains("/api/student/")) {
            if (role == null || role != 3) {
                writeJson(response, 403, "无权访问学生接口");
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }

        // 通知列表：登录就能看（学生/教师都能拉）
        if (uri.contains("/api/notice/list")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 其余所有接口（exam / admin / submission / config / 通知增删）只给教师或管理员
        if (!isStaff) {
            writeJson(response, 403, "仅教师或管理员可访问");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void writeJson(HttpServletResponse response, int code, String msg) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(code);
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\"}");
    }
}