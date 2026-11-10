package com.henu.exam.servlet;

import com.henu.exam.dao.UserDao;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

public class InitAdminListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            new UserDao().initDefaultAdmin();
            System.out.println("默认管理员初始化完成，账号：admin / admin");
        } catch (Exception e) {
            System.err.println("默认管理员初始化失败：" + e.getMessage());
        }
    }
}