package com.henu.exam.listener;

import com.henu.exam.dao.ExamDao;
import com.henu.exam.dao.SystemConfigDao;
import com.henu.exam.entity.Exam;
import com.henu.exam.util.LogUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.util.List;

// 后台定时任务（#48）：自动开启到点的考试、自动结束超时的考试
// 周期读 system_config.timer_interval（秒），默认 60
public class ExamAutoTaskListener implements ServletContextListener {

    private static final Logger log = LogUtil.getLogger(ExamAutoTaskListener.class);

    private final ExamDao examDao = new ExamDao();
    private final SystemConfigDao configDao = new SystemConfigDao();

    private volatile boolean running = false;
    private Thread worker;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        running = true;
        worker = new Thread(this::loop, "exam-auto-task");
        worker.setDaemon(true);
        worker.start();
        log.info("考试定时任务已启动, 检查周期读配置 timer_interval（默认 60 秒）");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        running = false;
        if (worker != null) {
            worker.interrupt();
            try {
                worker.join(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        log.info("考试定时任务已停止");
    }

    private void loop() {
        while (running) {
            int interval = configDao.getInt("timer_interval", 60);
            if (interval < 10) {
                interval = 10; // 防止配置写错把数据库扫爆
            }
            try {
                Thread.sleep(interval * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            if (!running) {
                return;
            }
            try {
                autoStartExams();
                autoEndExams();
            } catch (Exception e) {
                // 单轮失败不退出，等下一轮
                log.error("考试定时任务单轮执行异常，等待下一轮", e);
            }
        }
    }

    /**
     * 自动开启：同一时间只允许一场考试，因此一轮最多开启一场。
     * 已有进行中的考试时整轮跳过；已过开始时间超过允许偏差的视为过期，不再自动开启。
     */
    private void autoStartExams() throws Exception {
        LocalDateTime now = LocalDateTime.now();

        Exam currentRunning = examDao.getCurrentRunning();
        if (currentRunning != null) {
            return;
        }

        List<Exam> notStarted = examDao.listByStatus(0);
        if (notStarted == null || notStarted.isEmpty()) {
            return;
        }

        int grace = configDao.getInt("manual_open_threshold", 15);

        for (Exam exam : notStarted) {
            if (exam.getAutoStart() == null || exam.getAutoStart() != 1) {
                continue;
            }
            if (exam.getStartTime() == null || exam.getStartTime().isAfter(now)) {
                continue;
            }
            // 到点超过允许偏差还没开的视为过期，不再自动开启（避免历史数据被翻出来）
            if (exam.getStartTime().plusMinutes(grace).isBefore(now)) {
                log.debug("跳过过期的自动开启考试, examId={}, startTime={}", exam.getId(), exam.getStartTime());
                continue;
            }

            int rows = examDao.startExam(exam.getId());
            if (rows > 0) {
                log.info("定时自动开启考试成功, examId={}, name={}, startTime={}",
                        exam.getId(), exam.getName(), exam.getStartTime());
            } else {
                log.warn("定时自动开启考试失败，影响行数为0, examId={}", exam.getId());
            }
            return; // 单场约束：一轮最多开一场
        }
    }

    // 进行中且已超过时长的考试 → 置为已结束
    private void autoEndExams() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        for (Exam exam : examDao.listByStatus(1)) {
            if (exam.getActualStartTime() == null || exam.getDuration() == null) {
                continue;
            }
            LocalDateTime endTime = exam.getActualStartTime().plusMinutes(exam.getDuration());
            if (endTime.isAfter(now)) {
                continue;
            }
            int rows = examDao.endExam(exam.getId());
            if (rows > 0) {
                log.info("定时自动结束考试成功, examId={}, name={}, actualStartTime={}, duration={}分钟",
                        exam.getId(), exam.getName(), exam.getActualStartTime(), exam.getDuration());
            } else {
                log.warn("定时自动结束考试失败，影响行数为0, examId={}", exam.getId());
            }
        }
    }
}
