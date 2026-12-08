package com.henu.exam.servlet;

import com.henu.exam.entity.Student;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.StudentService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentServlet extends HttpServlet {
    private StudentService studentService = new StudentService();
    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(StudentServlet.class);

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
        String examIdStr = req.getParameter("examId");
        String idStr = req.getParameter("id");

        try {
            if ("list".equals(action)) {
                Integer examId = Integer.parseInt(examIdStr);
                List<Student> list = studentService.listStudents(examId);
                result.put("code", 200);
                result.put("data", list);
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

            } else if ("delete".equals(action)) {
                Integer id = Integer.parseInt(idStr);
                studentService.deleteStudent(id);

                // 2. 记录业务操作日志 (INFO)
                log.info("删除学生成功, id={}", id);

                result.put("code", 200);
                result.put("msg", "删除成功");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }
        } catch (Exception e) {
            // 3. 替换 printStackTrace，记录参数方便排错
            log.error("学生管理接口(GET)发生系统异常, action={}, examId={}, id={}", action, examIdStr, idStr, e);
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

                // 记录更新操作 (INFO)
                log.info("修改学生信息成功, id={}, name={}", id, name);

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

                // 记录新增操作 (INFO)
                log.info("新增单个学生成功, examId={}, studentNo={}, name={}", examId, studentNo, name);

                result.put("code", 200);
                result.put("msg", "添加成功");
            }
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (BusinessException e) {
            // 记录业务异常
            log.warn("学生管理业务受限: {}, action={}", e.getMessage(), action);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            // 替换 printStackTrace
            log.error("学生管理接口(POST)发生系统异常, action={}", action, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}