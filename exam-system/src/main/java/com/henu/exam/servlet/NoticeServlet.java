package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.NoticeDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.Notice;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NoticeServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();
    private final ExamDao examDao = new ExamDao();
    private final SystemConfigDao systemConfigDao = new SystemConfigDao();
    private static final Logger log = LogUtil.getLogger(NoticeServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        HttpSession session = req.getSession(false);
        User loginUser = (session == null) ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            result.put("code", 401);
            result.put("msg", "未登录，请先登录");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            if (req.getRequestURI().endsWith("/list")) {
                handleList(req, session, loginUser, result);
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
            }
        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
        } catch (Exception e) {
            log.error("通知查询接口系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        HttpSession session = req.getSession(false);
        User loginUser = (session == null) ? null : (User) session.getAttribute("loginUser");
        if (loginUser == null) {
            result.put("code", 401);
            result.put("msg", "未登录，请先登录");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        if (!AuthUtil.isStaff(session) && !AuthUtil.isAdmin(session)) {
            result.put("code", 403);
            result.put("msg", "仅教师或管理员可访问");
            resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
            return;
        }

        try {
            String uri = req.getRequestURI();
            if (uri.endsWith("/add")) {
                handleAdd(req, loginUser, result);
            } else if (uri.endsWith("/delete")) {
                handleDelete(req, session, loginUser, result);
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
            }
        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
        } catch (Exception e) {
            log.error("通知管理接口系统异常", e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }

    private void handleAdd(HttpServletRequest req, User loginUser, Map<String, Object> result)
            throws Exception {
        String examIdStr = trim(req.getParameter("examId"));
        String content = trim(req.getParameter("content"));

        if (examIdStr.isEmpty()) {
            throw new BusinessException("缺少考试ID参数");
        }
        if (content.isEmpty()) {
            throw new BusinessException("通知内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException("通知内容不能超过500字");
        }

        Integer examId = parseInt(examIdStr, "考试ID格式不正确");
        Exam exam = examDao.getById(examId);
        if (exam == null) {
            throw new BusinessException("考试不存在");
        }
        if (exam.getStatus() == null || exam.getStatus() != 1) {
            throw new BusinessException("仅进行中的考试可发布通知");
        }

        Integer teacherId = loginUser.getId();
        if (teacherId == null) {
            throw new BusinessException("登录信息异常，请重新登录");
        }

        noticeDao.insert(examId, teacherId, content);
        log.info("发布考试通知成功, examId={}, teacherId={}, contentLength={}",
                examId, teacherId, content.length());

        result.put("code", 200);
        result.put("msg", "发布成功");
    }

    private void handleDelete(HttpServletRequest req, HttpSession session, User loginUser,
                              Map<String, Object> result) throws Exception {
        String idStr = trim(req.getParameter("id"));
        if (idStr.isEmpty()) {
            throw new BusinessException("缺少通知ID参数");
        }
        Integer id = parseInt(idStr, "通知ID格式不正确");

        Notice notice = noticeDao.getById(id);
        if (notice == null) {
            throw new BusinessException("通知不存在");
        }

        boolean isAdmin = AuthUtil.isAdmin(session);
        Integer currentUserId = loginUser.getId();
        if (!isAdmin && (currentUserId == null || !currentUserId.equals(notice.getTeacherId()))) {
            throw new BusinessException("仅发布者本人或管理员可删除");
        }

        noticeDao.deleteById(id);
        log.info("删除考试通知成功, noticeId={}, examId={}, teacherId={}, operatorId={}",
                id, notice.getExamId(), notice.getTeacherId(), currentUserId);

        result.put("code", 200);
        result.put("msg", "删除成功");
    }

    private void handleList(HttpServletRequest req, HttpSession session, User loginUser,
                            Map<String, Object> result) throws Exception {
        String examIdStr = trim(req.getParameter("examId"));
        if (examIdStr.isEmpty()) {
            throw new BusinessException("缺少考试ID参数");
        }
        Integer examId = parseInt(examIdStr, "考试ID格式不正确");

        if (loginUser.getRole() != null && loginUser.getRole() == 3) {
            Object sessionExamId = session.getAttribute("examId");
            if (!(sessionExamId instanceof Integer) || !sessionExamId.equals(examId)) {
                result.put("code", 403);
                result.put("msg", "学生只能查看自己所在考试的通知");
                return;
            }
        }

        int keepMinutes = systemConfigDao.getInt("notice_keep_minutes", 120);
        List<Notice> notices = noticeDao.listValidByExamId(examId, keepMinutes);

        List<Map<String, Object>> data = new ArrayList<>();
        for (Notice n : notices) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", n.getId());
            item.put("content", n.getContent());
            item.put("createTime", n.getCreateTime());
            item.put("teacherName", n.getTeacherName());
            data.add(item);
        }

        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("data", data);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private Integer parseInt(String s, String errorMsg) throws BusinessException {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new BusinessException(errorMsg);
        }
    }
}