package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.LoginBindDao;
import com.henu.exam.dao.StudentDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.LoginBind;
import com.henu.exam.entity.Student;
import com.henu.exam.entity.User;
import com.henu.exam.util.IpUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// 进入考试：校验考试状态 + 名单 + 一学号一 IP 绑定
public class StudentEnterExamServlet extends HttpServlet {

    private ExamDao examDao = new ExamDao();
    private StudentDao studentDao = new StudentDao();
    private LoginBindDao loginBindDao = new LoginBindDao();

    private static final Logger log = LogUtil.getLogger(StudentEnterExamServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");

        HttpSession session = req.getSession(false);
        User loginUser = (session == null) ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null || loginUser.getRole() == null || loginUser.getRole() != 3) {
            writeJson(resp, 401, "未登录，请先登录");
            return;
        }

        String stuNo = (String) session.getAttribute("stuNo");
        String examIdStr = req.getParameter("examId");

        try {
            if (stuNo == null || stuNo.trim().isEmpty()) {
                writeJson(resp, 401, "登录信息已失效，请重新登录");
                return;
            }
            if (examIdStr == null || examIdStr.trim().isEmpty()) {
                writeJson(resp, 400, "缺少考试ID参数");
                return;
            }

            Integer examId;
            try {
                examId = Integer.valueOf(examIdStr.trim());
            } catch (NumberFormatException nfe) {
                writeJson(resp, 400, "考试ID格式不正确");
                return;
            }

            Exam exam = examDao.getById(examId);
            if (exam == null) {
                writeJson(resp, 400, "考试不存在");
                return;
            }
            Integer status = exam.getStatus();
            if (status != null && status == 0) {
                writeJson(resp, 400, "考试尚未开始");
                return;
            }
            if (status != null && (status == 2 || status == 3)) {
                writeJson(resp, 400, "考试已结束");
                return;
            }

            Student stu = studentDao.findByExamIdAndNo(examId, stuNo);
            if (stu == null) {
                log.warn("进入考试被拒: 不在本场名单, examId={}, stuNo={}", examId, stuNo);
                writeJson(resp, 400, "你不在本场考试名单中");
                return;
            }

            String ip = IpUtil.getClientIp(req);

            // 性能测试临时开关：只有 -Dexam.perf.skipIpBind=true 时才跳过 IP 绑定校验
            boolean skipIpBind = Boolean.parseBoolean(System.getProperty("exam.perf.skipIpBind", "false"));
            if (skipIpBind) {
                log.info("压测模式跳过 IP 绑定校验, examId={}, stuNo={}", examId, stuNo);
            } else {
                LoginBind bound = loginBindDao.findByExamAndStudent(examId, stu.getId());
                if (bound != null) {
                    if (ip.equals(bound.getIpAddress())) {
                        // 同人同机重复进入：放行，只刷新时间
                        loginBindDao.updateLoginTime(bound.getId());
                        log.info("学生重复进入考试, 刷新登录时间, examId={}, stuNo={}, ip={}", examId, stuNo, ip);
                    } else {
                        log.warn("进入考试被拒: 学号已在其他机器绑定, examId={}, stuNo={}, boundIp={}, ip={}",
                                examId, stuNo, bound.getIpAddress(), ip);
                        writeJson(resp, 400, "该学号已在其他计算机登录，请联系监考教师解除锁定");
                        return;
                    }
                } else {
                    LoginBind occupied = loginBindDao.findByExamAndIp(examId, ip);
                    if (occupied != null) {
                        log.warn("进入考试被拒: 本机已被其他学生占用, examId={}, stuNo={}, ip={}", examId, stuNo, ip);
                        writeJson(resp, 400, "本机已被其他学生登录");
                        return;
                    }
                    try {
                        loginBindDao.insert(examId, stu.getId(), ip);
                    } catch (SQLException se) {
                        // 并发下两个请求同时到，靠唯一键兜底
                        String businessMsg = resolveConflict(se);
                        if (businessMsg != null) {
                            log.warn("进入考试绑定冲突, examId={}, stuNo={}, ip={}, detail={}",
                                    examId, stuNo, ip, se.getMessage());
                            writeJson(resp, 400, businessMsg);
                            return;
                        }
                        throw se;
                    }
                }
            }

            session.setAttribute("examId", examId);
            session.setAttribute("stuId", stu.getId());

            log.info("学生进入考试成功, examId={}, stuNo={}, name={}, ip={}", examId, stuNo, stu.getName(), ip);

            Map<String, Object> data = new HashMap<>();
            data.put("examId", examId);
            data.put("studentId", stu.getId());
            data.put("studentNo", stu.getStudentNo());
            data.put("ip", ip);

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("msg", "进入考试成功");
            result.put("data", data);
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));

        } catch (Exception e) {
            log.error("学生进入考试异常, stuNo={}, examId={}", stuNo, examIdStr, e);
            writeJson(resp, 500, "系统繁忙，请稍后重试");
        }
    }

    // 按唯一键名判断冲突类型
    private String resolveConflict(SQLException e) {
        String detail = e.getMessage() == null ? "" : e.getMessage();
        if (detail.contains("uk_exam_student")) {
            return "该学号已在其他计算机登录，请联系监考教师解除锁定";
        }
        if (detail.contains("uk_exam_ip")) {
            return "本机已被其他学生登录";
        }
        return null;
    }

    private void writeJson(HttpServletResponse resp, int code, String msg) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}