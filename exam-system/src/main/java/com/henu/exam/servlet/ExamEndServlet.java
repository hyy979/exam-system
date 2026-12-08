package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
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

// 结束考试接口
public class ExamEndServlet extends HttpServlet {
    private static final Logger log = LogUtil.getLogger(ExamEndServlet.class);

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        String idStr = request.getParameter("id");

        // 获取当前操作人
        HttpSession session = request.getSession(false);
        String operator = "未知用户";
        if (session != null && session.getAttribute("loginUser") != null) {
            User user = (User) session.getAttribute("loginUser");
            operator = user.getUsername();
        }

        try {
            if (idStr == null || idStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "考试ID不能为空");
            } else {
                ExamDao examDao = new ExamDao();
                Exam exam = examDao.getById(Integer.parseInt(idStr));

                if (exam == null) {
                    result.put("code", 400);
                    result.put("msg", "考试不存在");
                } else if (exam.getStatus() != 1) {
                    result.put("code", 400);
                    result.put("msg", "仅进行中的考试可结束");
                } else {
                    int rows = examDao.endExam(exam.getId());
                    if (rows > 0) {
                        // 关键埋点：记录结束日志 (INFO)
                        log.info("考试结束成功, examId={}, operator={}", exam.getId(), operator);
                        result.put("code", 200);
                        result.put("msg", "考试已结束");
                    } else {
                        log.warn("考试结束失败，数据库更新影响行数为0, examId={}", exam.getId());
                        result.put("code", 500);
                        result.put("msg", "结束失败");
                    }
                }
            }
        } catch (Exception e) {
            // 记录异常，对外脱敏
            log.error("结束考试发生系统异常, examId={}, operator={}", idStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        JsonUtil.getMapper().writeValue(response.getWriter(), result);
    }
}