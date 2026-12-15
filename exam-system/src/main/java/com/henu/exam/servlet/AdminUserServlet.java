package com.henu.exam.servlet;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.UserDao;
import com.henu.exam.entity.User;
import com.henu.exam.exception.BusinessException;
import com.henu.exam.util.AuthUtil;
import com.henu.exam.util.JsonUtil;
import com.henu.exam.util.LogUtil;
import com.henu.exam.util.MD5Util;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminUserServlet extends HttpServlet {

    private UserDao userDao = new UserDao();
    private ExamDao examDao = new ExamDao();
    private static final Logger log = LogUtil.getLogger(AdminUserServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isAdmin(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "仅管理员可访问");
            write(resp, result);
            return;
        }

        String uri = req.getRequestURI();

        try {
            if (uri.endsWith("/teacherList")) {
                handleTeacherList(req, result);
            } else if (uri.endsWith("/adminList")) {
                handleAdminList(req, result);
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
            }
        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
        } catch (Exception e) {
            log.error("管理员查询接口系统异常, uri={}", uri, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        write(resp, result);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        Map<String, Object> result = new HashMap<>();

        if (!AuthUtil.isAdmin(req.getSession(false))) {
            result.put("code", 403);
            result.put("msg", "仅管理员可访问");
            write(resp, result);
            return;
        }

        String uri = req.getRequestURI();

        try {
            if (uri.endsWith("/addTeacher")) {
                handleAddTeacher(req, result);
            } else if (uri.endsWith("/updateTeacher")) {
                handleUpdateTeacher(req, result);
            } else if (uri.endsWith("/deleteTeacher")) {
                handleDeleteTeacher(req, result);
            } else if (uri.endsWith("/setAdmin")) {
                handleSetAdmin(req, result);
            } else if (uri.endsWith("/addAdmin")) {
                handleAddAdmin(req, result);
            } else if (uri.endsWith("/removeAdmin")) {
                handleRemoveAdmin(req, result);
            } else {
                result.put("code", 400);
                result.put("msg", "参数错误");
            }
        } catch (BusinessException e) {
            result.put("code", 400);
            result.put("msg", e.getMessage());
        } catch (Exception e) {
            log.error("管理员账号管理接口系统异常, uri={}", uri, e);
            result.put("code", 500);
            result.put("msg", "系统繁忙，请稍后重试");
        }

        write(resp, result);
    }

    private void handleTeacherList(HttpServletRequest req, Map<String, Object> result) throws Exception {
        String keyword = req.getParameter("keyword");
        if (keyword == null) keyword = req.getParameter("search");

        int page = parseIntDefault(req.getParameter("page"), 1);
        int pageSize = parseIntDefault(req.getParameter("pageSize"), 10);
        if (page < 1) page = 1;
        if (pageSize < 1 || pageSize > 200) pageSize = 10;
        int offset = (page - 1) * pageSize;

        List<User> list = userDao.listTeachers(keyword, offset, pageSize);
        int total = userDao.countTeachers(keyword);

        Map<String, Object> data = new HashMap<>();
        data.put("total", total);
        data.put("page", page);
        data.put("pageSize", pageSize);
        data.put("list", toUserMapList(list));

        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("data", data);
    }

    private void handleAdminList(HttpServletRequest req, Map<String, Object> result) throws Exception {
        String keyword = req.getParameter("keyword");
        if (keyword == null) keyword = req.getParameter("search");

        int page = parseIntDefault(req.getParameter("page"), 1);
        int pageSize = parseIntDefault(req.getParameter("pageSize"), 10);
        if (page < 1) page = 1;
        if (pageSize < 1 || pageSize > 200) pageSize = 10;
        int offset = (page - 1) * pageSize;

        List<User> list = userDao.listAdmins(keyword, offset, pageSize);
        int total = userDao.countAdmins(keyword);

        Map<String, Object> data = new HashMap<>();
        data.put("total", total);
        data.put("page", page);
        data.put("pageSize", pageSize);
        data.put("list", toUserMapList(list));

        result.put("code", 200);
        result.put("msg", "查询成功");
        result.put("data", data);
    }

    private void handleAddTeacher(HttpServletRequest req, Map<String, Object> result) throws Exception {
        String username = trim(req.getParameter("username"));
        String name = trim(req.getParameter("name"));
        String password = trim(req.getParameter("password"));

        if (username == null || username.isEmpty() || name == null || name.isEmpty()) {
            throw new BusinessException("工号和姓名不能为空");
        }
        if (userDao.getByUsername(username) != null) {
            throw new BusinessException("该工号已存在");
        }
        if (password == null || password.isEmpty()) {
            password = "123456";
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(MD5Util.encrypt(password));
        user.setName(name);
        user.setRole(2);
        user.setIsAdmin(0);

        userDao.insertUser(user);
        log.info("管理员新增教师成功, username={}, name={}", username, name);

        result.put("code", 200);
        result.put("msg", "新增教师成功");
    }

    private void handleUpdateTeacher(HttpServletRequest req, Map<String, Object> result) throws Exception {
        Integer id = parseIntParam(req.getParameter("id"));
        User exist = userDao.getById(id);
        if (exist == null || exist.getRole() == null || exist.getRole() != 2) {
            throw new BusinessException("教师不存在");
        }

        String username = trim(req.getParameter("username"));
        String name = trim(req.getParameter("name"));
        if (username == null || username.isEmpty()) username = exist.getUsername();
        if (name == null || name.isEmpty()) name = exist.getName();

        User byName = userDao.getByUsername(username);
        if (byName != null && !byName.getId().equals(id)) {
            throw new BusinessException("该工号已存在");
        }

        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setName(name);

        int rows = userDao.updateTeacher(user);
        if (rows <= 0) {
            throw new BusinessException("修改失败");
        }

        log.info("管理员修改教师信息成功, id={}, username={}, name={}", id, username, name);
        result.put("code", 200);
        result.put("msg", "修改成功");
    }

    private void handleDeleteTeacher(HttpServletRequest req, Map<String, Object> result) throws Exception {
        Integer id = parseIntParam(req.getParameter("id"));
        User teacher = userDao.getById(id);

        if (teacher == null || teacher.getRole() == null || teacher.getRole() != 2) {
            throw new BusinessException("教师不存在");
        }

        if (teacher.getIsAdmin() != null && teacher.getIsAdmin() == 1
                && userDao.countAdmins() <= 1) {
            throw new BusinessException("系统至少需保留一个管理员账号");
        }

        int examCount = examDao.countByCreatorId(id);
        String confirm = req.getParameter("confirm");
        boolean confirmed = "1".equals(confirm) || "true".equalsIgnoreCase(confirm);

        if (examCount > 0 && !confirmed) {
            result.put("code", 400);
            result.put("msg", "该教师存在关联考试，请确认后再次删除");
            Map<String, Object> data = new HashMap<>();
            data.put("needConfirm", true);
            data.put("examCount", examCount);
            result.put("data", data);
            return;
        }

        userDao.deleteById(id);
        log.info("管理员删除教师成功, id={}, username={}", id, teacher.getUsername());
        result.put("code", 200);
        result.put("msg", "删除成功");
    }

    private void handleSetAdmin(HttpServletRequest req, Map<String, Object> result) throws Exception {
        Integer id = parseIntParam(req.getParameter("id"));
        User user = userDao.getById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }

        String isAdminStr = req.getParameter("isAdmin");
        String action = req.getParameter("action");
        boolean set;
        if (isAdminStr != null && !isAdminStr.trim().isEmpty()) {
            set = "1".equals(isAdminStr.trim()) || "true".equalsIgnoreCase(isAdminStr.trim());
        } else if ("set".equalsIgnoreCase(action)) {
            set = true;
        } else if ("cancel".equalsIgnoreCase(action)) {
            set = false;
        } else {
            throw new BusinessException("缺少 isAdmin 参数");
        }

        if (set) {
            // 已经是管理员（role=1 或 is_admin=1），幂等处理
            boolean alreadyAdmin = (user.getRole() != null && user.getRole() == 1)
                    || (user.getIsAdmin() != null && user.getIsAdmin() == 1);
            if (alreadyAdmin) {
                userDao.updateIsAdmin(id, 1);
                result.put("code", 200);
                result.put("msg", "指定管理员成功");
                return;
            }
            // 仅允许从现有教师中指定管理员
            if (user.getRole() == null || user.getRole() != 2) {
                throw new BusinessException("仅可从现有教师中指定管理员");
            }
            // 按 #41 依赖说明：指定管理员只改 is_admin，不改 role
            userDao.updateIsAdmin(id, 1);
            log.info("指定管理员成功, id={}, username={}", id, user.getUsername());
            result.put("code", 200);
            result.put("msg", "指定管理员成功");
        } else {
            if (isBuiltinAdmin(user)) {
                throw new BusinessException("系统内置管理员账号不可取消，请先将某位教师设为管理员");
            }
            if (user.getIsAdmin() == null || user.getIsAdmin() != 1) {
                throw new BusinessException("该账号不是管理员");
            }
            if (userDao.countAdmins() <= 1) {
                throw new BusinessException("系统至少需保留一个管理员账号");
            }
            if (user.getRole() != null && user.getRole() == 1) {
                userDao.demoteAdmin(id);
            } else {
                userDao.updateIsAdmin(id, 0);
            }
            log.info("取消管理员成功, id={}, username={}", id, user.getUsername());
            result.put("code", 200);
            result.put("msg", "取消管理员成功");
        }
    }

    private void handleAddAdmin(HttpServletRequest req, Map<String, Object> result) throws Exception {
        String idStr = req.getParameter("id");

        // 从现有教师中指定为管理员
        if (idStr != null && !idStr.trim().isEmpty()) {
            Integer id = parseIntParam(idStr);
            User user = userDao.getById(id);
            if (user == null) {
                throw new BusinessException("账号不存在");
            }
            boolean alreadyAdmin = (user.getRole() != null && user.getRole() == 1)
                    || (user.getIsAdmin() != null && user.getIsAdmin() == 1);
            if (alreadyAdmin) {
                userDao.updateIsAdmin(id, 1);
                result.put("code", 200);
                result.put("msg", "指定管理员成功");
                return;
            }
            if (user.getRole() == null || user.getRole() != 2) {
                throw new BusinessException("仅可从现有教师中指定管理员");
            }
            userDao.updateIsAdmin(id, 1);
            log.info("从现有账号指定管理员成功, id={}, username={}", id, user.getUsername());
            result.put("code", 200);
            result.put("msg", "指定管理员成功");
            return;
        }

        // 直接新增管理员账号
        String username = trim(req.getParameter("username"));
        String name = trim(req.getParameter("name"));
        String password = trim(req.getParameter("password"));

        if (username == null || username.isEmpty() || name == null || name.isEmpty()) {
            throw new BusinessException("工号和姓名不能为空");
        }
        if (userDao.getByUsername(username) != null) {
            throw new BusinessException("该工号已存在");
        }
        if (password == null || password.isEmpty()) {
            password = "123456";
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setPassword(MD5Util.encrypt(password));
        admin.setName(name);
        admin.setRole(1);
        admin.setIsAdmin(1);

        userDao.insertUser(admin);
        log.info("直接新增管理员成功, username={}, name={}", username, name);
        result.put("code", 200);
        result.put("msg", "新增管理员成功");
    }

    private void handleRemoveAdmin(HttpServletRequest req, Map<String, Object> result) throws Exception {
        Integer id = parseIntParam(req.getParameter("id"));
        User user = userDao.getById(id);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }

        if (isBuiltinAdmin(user)) {
            throw new BusinessException("系统内置管理员账号不可取消，请先将某位教师设为管理员");
        }

        if (user.getIsAdmin() == null || user.getIsAdmin() != 1) {
            throw new BusinessException("该账号不是管理员");
        }

        if (userDao.countAdmins() <= 1) {
            throw new BusinessException("系统至少需保留一个管理员账号");
        }

        if (user.getRole() != null && user.getRole() == 1) {
            userDao.demoteAdmin(id);
        } else {
            userDao.updateIsAdmin(id, 0);
        }
        log.info("取消管理员成功, id={}, username={}", id, user.getUsername());
        result.put("code", 200);
        result.put("msg", "取消管理员成功");
    }

    private boolean isBuiltinAdmin(User user) {
        return user != null
                && user.getRole() != null && user.getRole() == 1
                && "admin".equalsIgnoreCase(user.getUsername());
    }

    private List<Map<String, Object>> toUserMapList(List<User> users) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("username", u.getUsername());
            map.put("name", u.getName());
            map.put("role", u.getRole());
            map.put("isAdmin", u.getIsAdmin());
            list.add(map);
        }
        return list;
    }

    private Integer parseIntParam(String s) throws BusinessException {
        if (s == null || s.trim().isEmpty()) {
            throw new BusinessException("缺少ID参数");
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("ID格式不正确");
        }
    }

    private int parseIntDefault(String s, int defaultValue) {
        if (s == null || s.trim().isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private String trim(String s) {
        return s == null ? null : s.trim();
    }

    private void write(HttpServletResponse resp, Map<String, Object> result) throws IOException {
        resp.getWriter().write(JsonUtil.getMapper().writeValueAsString(result));
    }
}