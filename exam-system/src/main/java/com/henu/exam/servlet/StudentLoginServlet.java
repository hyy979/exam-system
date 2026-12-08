package com.henu.exam.servlet;

import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.User;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

// 学生登录：只校验学号 + 姓名，不绑 IP、不带 examId
public class StudentLoginServlet extends HttpServlet {

    private final StudentDao studentDao = new StudentDao();
    private static final Logger log = LogUtil.getLogger(StudentLoginServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        String studentNo = trim(req.getParameter("studentNo"));
        String name = trim(req.getParameter("name"));

        try {
            if (studentNo.isEmpty() || name.isEmpty()) {
                writeJson(resp, 400, "学号和姓名不能为空");
                return;
            }

            Student stu = studentDao.findByStudentNo(studentNo);
            // 学号不存在和姓名不匹配返回同一句，避免被枚举学号
            if (stu == null || !name.equals(stu.getName())) {
                log.warn("学生登录失败: 学号或姓名不匹配, studentNo={}", studentNo);
                writeJson(resp, 400, "学号不存在或姓名不匹配");
                return;
            }

            User loginUser = new User();
            loginUser.setUsername(stu.getStudentNo());
            loginUser.setName(stu.getName());
            loginUser.setRole(3);
            loginUser.setIsAdmin(0);

            HttpSession session = req.getSession();
            session.setAttribute("loginUser", loginUser);
            session.setAttribute("stuNo", stu.getStudentNo());
            session.setAttribute("stuName", stu.getName());
            // 换人登录时清掉上一场的考试绑定，防止串场
            session.removeAttribute("examId");
            session.removeAttribute("stuId");
            session.setMaxInactiveInterval(3600);

            log.info("学生登录成功, studentNo={}, name={}", stu.getStudentNo(), stu.getName());

            Map<String, Object> data = new HashMap<>();
            data.put("studentNo", stu.getStudentNo());
            data.put("name", stu.getName());

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("msg", "登录成功");
            result.put("data", data);
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (Exception e) {
            log.error("学生登录异常, studentNo={}", studentNo, e);
            writeJson(resp, 500, "系统繁忙，请稍后重试");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    // 与 LoginServlet 保持一致：HTTP 状态恒为 200，业务码放 body，前端才读得到 msg
    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}