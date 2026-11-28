package com.henu.exam.servlet;

import com.henu.exam.entity.Student;
import com.henu.exam.service.StudentService;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 1. 修改路径：加上 /exam
//@WebServlet("/api/exam/student/manage")
public class StudentServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        String action = req.getParameter("action");
        Map<String, Object> result = new HashMap<>();

        try {
            if ("list".equals(action)) {
                Integer examId = Integer.parseInt(req.getParameter("examId"));
                List<Student> list = studentService.listStudents(examId);

                result.put("code", 200);
                result.put("data", list); // Jackson 会自动把 List 转成 JSON 数组
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

            } else if ("delete".equals(action)) {
                Integer id = Integer.parseInt(req.getParameter("id"));
                studentService.deleteStudent(id);

                result.put("code", 200);
                result.put("msg", "删除成功");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        try {
            Integer examId = Integer.parseInt(req.getParameter("examId"));
            String studentNo = req.getParameter("studentNo");
            String name = req.getParameter("name");
            String className = req.getParameter("className");

            Student s = new Student();
            s.setExamId(examId);
            s.setStudentNo(studentNo);
            s.setName(name);
            s.setClassName(className);

            studentService.addSingleStudent(s);
            result.put("code", 200);
            result.put("msg", "添加成功");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            // 注意这里：如果是自己抛的业务异常（比如学号已存在），可以把异常消息放出来；如果是系统异常则隐藏
            if (e.getMessage() != null && e.getMessage().contains("已在当前考试")) {
                result.put("msg", e.getMessage());
            } else {
                result.put("msg", "系统繁忙，请稍后重试");
            }
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}