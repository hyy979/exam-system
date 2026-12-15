package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Map;

// 删除考试接口
public class ExamDeleteServlet extends HttpServlet {
    // 1. 引入 Logger
    private static final Logger log = LogUtil.getLogger(ExamDeleteServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        String idStr = request.getParameter("id");

        // 获取当前操作人，方便记录日志
        User loginUser = (User) request.getSession().getAttribute("loginUser");
        String operator = (loginUser != null) ? loginUser.getUsername() : "未知用户";

        try {
            if (idStr == null || idStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "考试ID不能为空");
            } else {
                boolean isAdmin = AuthUtil.isAdmin(request.getSession());
                int allowTeacherDelete = new SystemConfigDao().getInt("allow_teacher_clean", 0);
                if (!isAdmin && allowTeacherDelete != 1) {
                    result.put("code", 403);
                    result.put("msg", "当前配置不允许教师删除考试，请联系管理员在系统配置中开启");
                } else {
                    ExamDao examDao = new ExamDao();
                    int rows = examDao.deleteById(Integer.parseInt(idStr));
                    if (rows > 0) {
                        log.info("删除考试成功, examId={}, operator={}", idStr, operator);
                        result.put("code", 200);
                        result.put("msg", "删除成功");
                    } else {
                        result.put("code", 400);
                        result.put("msg", "删除失败：仅未开始或已清理的考试可以删除");
                    }
                }
            }
        } catch (Exception e) {
            // 3. 替换 printStackTrace，记录异常并脱敏返回
            log.error("删除考试发生系统异常, examId={}, operator={}", idStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}