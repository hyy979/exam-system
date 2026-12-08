package com.henu.exam.servlet;

import com.henu.exam.dao.UserDao;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.apache.logging.log4j.Logger;

public class InitAdminListener implements ServletContextListener {
    // 1. 引入统一的 Logger
    private static final Logger log = LogUtil.getLogger(InitAdminListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        try {
            new UserDao().initDefaultAdmin();
            // 2. 替换 System.out，记录启动成功的 INFO 日志
            log.info("项目启动成功，默认管理员初始化完成 (账号: admin)");
        } catch (Exception e) {
            // 3. 替换 System.err，记录带堆栈的 ERROR 日志，方便追溯问题
            log.error("默认管理员初始化失败，请检查数据库连接！", e);
        }
    }
}