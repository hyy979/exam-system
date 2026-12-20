package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.dao.SystemConfigDao;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

// 开启考试接口
public class ExamStartServlet extends HttpServlet {
    private static final Logger log = LogUtil.getLogger(ExamStartServlet.class);

    // 提成字段，便于测试注入 Mock
    private ExamDao examDao = new ExamDao();
    private SystemConfigDao systemConfigDao = new SystemConfigDao();
    private StudentDao studentDao = new StudentDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        String idStr = request.getParameter("id");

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
                Exam exam = examDao.getById(Integer.parseInt(idStr));

                if (exam == null) {
                    result.put("code", 400);
                    result.put("msg", "考试不存在");
                } else if (exam.getStatus() != 0) {
                    result.put("code", 400);
                    result.put("msg", "仅未开始的考试可开启");
                } else {
                    Exam running = examDao.getCurrentRunning();
                    if (running != null) {
                        result.put("code", 400);
                        result.put("msg", "当前已有考试进行中，同一时间只允许开启一场");
                    } else {
                        int deviation = systemConfigDao.getInt("manual_open_threshold", 15);
                        long minutes = Duration.between(LocalDateTime.now(), exam.getStartTime()).toMinutes();
                        if (Math.abs(minutes) > deviation) {
                            result.put("code", 400);
                            result.put("msg", "不在允许开启时间范围内（偏差±" + deviation + "分钟）");
                        } else if (studentDao.listByExamId(exam.getId()).isEmpty()) {
                            log.warn("开启考试被拒：学生名单为空, examId={}, operator={}", exam.getId(), operator);
                            result.put("code", 400);
                            result.put("msg", "请先添加学生名单再开启考试");
                        } else {
                            int rows = examDao.startExam(exam.getId());
                            if (rows > 0) {
                                log.info("考试开启成功, examId={}, operator={}, 允许偏差={}分钟", exam.getId(), operator, deviation);
                                result.put("code", 200);
                                result.put("msg", "考试已开启");
                            } else {
                                log.warn("考试开启失败，数据库更新影响行数为0, examId={}", exam.getId());
                                result.put("code", 500);
                                result.put("msg", "开启失败");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("开启考试发生系统异常, examId={}, operator={}", idStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        JsonUtil.getMapper().writeValue(response.getWriter(), result);
    }
}