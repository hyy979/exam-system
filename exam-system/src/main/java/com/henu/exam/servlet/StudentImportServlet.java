package com.henu.exam.servlet;

import com.henu.exam.exception.BusinessException;
import com.henu.exam.service.StudentService;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class StudentImportServlet extends HttpServlet {
    private StudentService studentService = new StudentService();
    // 1. 引入日志
    private static final Logger log = LogUtil.getLogger(StudentImportServlet.class);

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

        // 把参数提取到外面，方便在 catch 中记录日志
        String examIdStr = req.getParameter("examId");

        try {
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                result.put("code", 400);
                result.put("msg", "参数错误：缺少考试ID");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }
            Integer examId = Integer.parseInt(examIdStr);
            Part filePart = req.getPart("file");

            if (filePart == null || filePart.getSize() == 0) {
                result.put("code", 400);
                result.put("msg", "未选择文件");
                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
                return;
            }

            try (InputStream in = filePart.getInputStream()) {
                StudentService.ImportResult importResult = studentService.importStudents(examId, in);

                // 2. 记录业务成功日志 (INFO)
                log.info("学生名单导入完成, examId={}, 成功={}, 重复={}, 非法={}",
                        examId, importResult.successCount, importResult.duplicateCount, importResult.invalidCount);

                result.put("code", 200);
                result.put("msg", "导入完成");
                Map<String, Object> data = new HashMap<>();
                data.put("success", importResult.successCount);
                data.put("duplicate", importResult.duplicateCount);
                data.put("invalid", importResult.invalidCount);
                data.put("invalidDetails", importResult.invalidDetails);
                data.put("duplicateDetails", importResult.duplicateDetails);
                result.put("data", data);

                resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            }
        } catch (BusinessException e) {
            // 记录业务异常 (WARN)
            log.warn("学生名单导入业务受限: {}, examId={}", e.getMessage(), examIdStr);
            result.put("code", 400);
            result.put("msg", e.getMessage());
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        } catch (Exception e) {
            // 3. 替换 printStackTrace，脱敏返回 400 或 500
            log.error("导入学生名单发生系统异常, examId={}", examIdStr, e);
            result.put("code", 400);
            result.put("msg", "文件格式错误，请上传 Excel 2003（.xls）文件");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
        }
    }
}