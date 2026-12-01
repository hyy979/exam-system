package com.henu.exam.servlet;

import com.henu.exam.entity.Student;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.StudentService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isStaff(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "无权限访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        String action = req.getParameter("action");

        try {
            if ("list".equals(action)) {
                Integer examId = Integer.parseInt(req.getParameter("examId"));
                List<Student> list = studentService.listStudents(examId);
                result.put("code", 200);
                result.put("data", list);
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

            } else if ("delete".equals(action)) {
                Integer id = Integer.parseInt(req.getParameter("id"));
                studentService.deleteStudent(id);
                result.put("code", 200);
                result.put("msg", "删除成功");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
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

        if (!AuthUtil.isStaff(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "无权限访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        // P0-3: 根据 action 区分新增和修改
        String action = req.getParameter("action");

        try {
            if ("update".equals(action)) {
                Integer id = Integer.parseInt(req.getParameter("id"));
                String name = req.getParameter("name");
                String className = req.getParameter("className");

                Student s = new Student();
                s.setId(id);
                s.setName(name);
                s.setClassName(className);

                studentService.updateStudent(s);
                result.put("code", 200);
                result.put("msg", "修改成功");
            } else {
                // 默认走新增逻辑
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
            }
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}