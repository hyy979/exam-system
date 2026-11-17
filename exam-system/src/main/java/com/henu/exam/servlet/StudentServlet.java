package com.henu.exam.servlet;

import com.henu.exam.entity.Student;
import com.henu.exam.service.StudentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/student/manage")
public class StudentServlet extends HttpServlet {
    private StudentService studentService = new StudentService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        String action = req.getParameter("action");

        try {
            if ("list".equals(action)) {
                // 查询列表
                Integer examId = Integer.parseInt(req.getParameter("examId"));
                List<Student> list = studentService.listStudents(examId);

                // 为了简单，手动拼装 JSON 数组返回（正式项目一般用 Gson/Jackson）
                StringBuilder json = new StringBuilder("{\"code\":200, \"data\":[");
                for (int i = 0; i < list.size(); i++) {
                    Student s = list.get(i);
                    json.append(String.format("{\"id\":%d, \"studentNo\":\"%s\", \"name\":\"%s\", \"className\":\"%s\"}",
                            s.getId(), s.getStudentNo(), s.getName(), s.getClassName()));
                    if (i < list.size() - 1) json.append(",");
                }
                json.append("]}");
                resp.getWriter().write(json.toString());

            } else if ("delete".equals(action)) {
                // 删除单个学生
                Integer id = Integer.parseInt(req.getParameter("id"));
                studentService.deleteStudent(id);
                resp.getWriter().write("{\"code\":200, \"msg\":\"删除成功\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.getWriter().write("{\"code\":500, \"msg\":\"" + e.getMessage() + "\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        try {
            // 单个添加学生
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
            resp.getWriter().write("{\"code\":200, \"msg\":\"添加成功\"}");
        } catch (Exception e) {
            e.printStackTrace();
            resp.getWriter().write("{\"code\":500, \"msg\":\"" + e.getMessage() + "\"}");
        }
    }
}