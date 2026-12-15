package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.entity.Exam;
import com.fasterxml.jackson.databind.ObjectMapper;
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

// 考试列表查询接口
public class ExamListServlet extends HttpServlet {
    // 1. 引入 Logger
    private static final Logger log = LogUtil.getLogger(ExamListServlet.class);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=utf-8");
        Map<String, Object> result = new HashMap<>();

        try {
            ExamDao examDao = new ExamDao();
            List<Exam> list = examDao.listAll();

            // 工作台统计卡片：#70 要求统计走 Servlet + DAO，不在 JSP 里算
            Map<String, Object> summary = new HashMap<>();
            summary.put("total", list.size());
            summary.put("running", examDao.countByStatus(1));   // 进行中
            summary.put("waiting", examDao.countByStatus(0));   // 待发布
            summary.put("ended", examDao.countByStatus(2));     // 已结束，备用

            result.put("code", 200);
            result.put("msg", "查询成功");
            result.put("data", list);
            result.put("summary", summary);

            // 工作台统计卡片：全部 / 进行中(1) / 待发布(0)
            result.put("total", examDao.countByStatus(null));
            result.put("running", examDao.countByStatus(1));
            result.put("waiting", examDao.countByStatus(0));
        } catch (Exception e) {
            // 2. 替换 printStackTrace，记录异常并脱敏返回
            log.error("查询考试列表发生系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        ObjectMapper mapper = JsonUtil.getMapper();
        mapper.writeValue(response.getWriter(), result);
    }
}