package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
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
                } else if (exam.getStatus() != 0) {
                    result.put("code", 400);
                    result.put("msg", "仅未开始的考试可开启");
                } else {
                    // 1. 校验当前是否有进行中的考试
                    Exam running = examDao.getCurrentRunning();
                    if (running != null) {
                        result.put("code", 400);
                        result.put("msg", "当前已有考试进行中，同一时间只允许开启一场");
                    } else {
                        // 2. 校验时间偏差（阈值读系统配置，默认 15 分钟）
                        int deviation = new SystemConfigDao().getInt("manual_open_threshold", 15);
                        long minutes = Duration.between(LocalDateTime.now(), exam.getStartTime()).toMinutes();
                        if (Math.abs(minutes) > deviation) {
                            result.put("code", 400);
                            result.put("msg", "不在允许开启时间范围内（偏差±" + deviation + "分钟）");
                        } else {
                            // 3. 开启考试
                            int rows = examDao.startExam(exam.getId());
                            if (rows > 0) {
                                // 关键埋点：记录开启日志 (INFO)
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
            // 记录异常，对外脱敏
            log.error("开启考试发生系统异常, examId={}, operator={}", idStr, operator, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        JsonUtil.getMapper().writeValue(response.getWriter(), result);
    }
}
