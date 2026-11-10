package com.henu.exam.servlet;

import com.henu.exam.util.DBUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;

// DBUtil功能测试Servlet
@WebServlet("/dbutil/test")
public class DBUtilTestServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        try {
            // 测试查询：读取默认管理员账号
            String sql = "select id, username, name from user where id = ?";
            Map<String, Object> user = DBUtil.queryOne(sql, 1);

            out.println("<h3>DBUtil 测试成功</h3>");
            out.println("<p>查询到的管理员信息：</p>");
            out.println("<p>ID：" + user.get("id") + "</p>");
            out.println("<p>用户名：" + user.get("username") + "</p>");
            out.println("<p>姓名：" + user.get("name") + "</p>");
        } catch (Exception e) {
            out.println("<h3>DBUtil 测试失败</h3>");
            out.println("<p>错误信息：" + e.getMessage() + "</p>");
            e.printStackTrace(out);
        }
    }
}