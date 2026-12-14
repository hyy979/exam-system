package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.SubmissionService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ExportInfoServlet extends HttpServlet {
    private SubmissionService submissionService = new SubmissionService();
    private ExamDao examDao = new ExamDao();
    private StudentDao studentDao = new StudentDao();
    private static final Logger log = LogUtil.getLogger(ExportInfoServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        String examIdStr = req.getParameter("examId");

        try {
            // 1. 权限校验（统一文案）
            if (!AuthUtil.isStaff(req.getSession(false))) {
                result.put("code", 403);
                result.put("msg", "仅教师或管理员可访问");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                throw new BusinessException("缺少考试ID参数");
            }

            // 2. 捕获非数字格式，转成业务异常 400
            Integer examId;
            try {
                examId = Integer.parseInt(examIdStr.trim());
            } catch (NumberFormatException e) {
                throw new BusinessException("考试ID格式不正确");
            }

            // 3. 获取考试信息
            Exam exam = examDao.getById(examId);
            if (exam == null) {
                throw new BusinessException("考试不存在");
            }

            // 4. 生成 Excel 字节流
            byte[] excelBytes = submissionService.generateSubmissionExcelBytes(examId);

            // 5. 设置响应头（Content-Disposition 对齐 #76：filename*=UTF-8''）
            String timestamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
            String rawFileName = exam.getName() + "_提交信息_" + timestamp + ".xls";
            String encodedFileName = URLEncoder.encode(rawFileName, "UTF-8").replaceAll("\\+", "%20");

            resp.setContentType("application/vnd.ms-excel");
            resp.setHeader("Content-Disposition",
                    "attachment; filename*=UTF-8''" + encodedFileName);

            // 6. 写入输出流
            try (OutputStream out = resp.getOutputStream()) {
                out.write(excelBytes);
                out.flush();
            }

            // 7. 记录 INFO 日志
            User loginUser = (User) req.getSession().getAttribute("loginUser");
            String operator = (loginUser != null) ? loginUser.getUsername() : "未知用户";
            int rowCount = studentDao.listByExamId(examId).size();

            log.info("导出提交信息 Excel 成功, examId={}, 行数={}, 操作人={}", examId, rowCount, operator);

        } catch (BusinessException e) {
            log.warn("导出提交信息业务受限: {}, examId={}", e.getMessage(), examIdStr);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            log.error("导出提交信息发生系统异常, examId={}", examIdStr, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
            if (!resp.isCommitted()) resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}