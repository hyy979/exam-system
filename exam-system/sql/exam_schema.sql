-- ============================================================
-- 上机考试管理系统 数据库建表脚本
-- 适配 MySQL 8.0+
-- ============================================================

-- 创建数据库（如果已存在可注释掉这行，直接USE你自己的库）
CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE exam_system;

-- ============================================================
-- 1. 用户表（管理员 + 教师统一账号）
-- ============================================================
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
                        `id` INT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
                        `username` VARCHAR(50) NOT NULL COMMENT '登录用户名/工号',
                        `password` VARCHAR(64) NOT NULL COMMENT '密码（MD5加密）',
                        `name` VARCHAR(50) NOT NULL COMMENT '真实姓名',
                        `role` TINYINT NOT NULL DEFAULT 1 COMMENT '角色：1-教师 2-管理员',
                        `is_admin` TINYINT NOT NULL DEFAULT 0 COMMENT '是否管理员：0-否 1-是',
                        `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                        `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 初始化默认管理员 admin/admin（密码admin已做MD5加密）
INSERT INTO `user` (`username`, `password`, `name`, `role`, `is_admin`)
VALUES ('admin', '21232f297a57a5a743894a0e4a801fc3', '系统管理员', 2, 1);

-- ============================================================
-- 2. 考试表
-- ============================================================
DROP TABLE IF EXISTS `exam`;
CREATE TABLE `exam` (
                        `id` INT NOT NULL AUTO_INCREMENT COMMENT '考试ID',
                        `name` VARCHAR(100) NOT NULL COMMENT '考试名称',
                        `start_time` DATETIME NOT NULL COMMENT '预定开始时间',
                        `auto_start` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自动开启：0-否 1-是',
                        `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-未开始 1-进行中 2-已结束 3-已清理',
                        `creator_id` INT NOT NULL COMMENT '创建者（教师ID）',
                        `paper_file` VARCHAR(255) DEFAULT NULL COMMENT '试卷文件路径',
                        `actual_start_time` DATETIME DEFAULT NULL COMMENT '实际开启时间',
                        `actual_end_time` DATETIME DEFAULT NULL COMMENT '实际结束时间',
                        `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                        PRIMARY KEY (`id`),
                        KEY `idx_creator` (`creator_id`),
                        KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试表';

-- ============================================================
-- 3. 学生名单表
-- ============================================================
DROP TABLE IF EXISTS `student`;
CREATE TABLE `student` (
                           `id` INT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                           `exam_id` INT NOT NULL COMMENT '所属考试ID',
                           `student_no` VARCHAR(30) NOT NULL COMMENT '学号',
                           `name` VARCHAR(50) NOT NULL COMMENT '姓名',
                           `class_name` VARCHAR(50) DEFAULT NULL COMMENT '班级',
                           `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导入时间',
                           PRIMARY KEY (`id`),
                           UNIQUE KEY `uk_exam_student` (`exam_id`, `student_no`),
                           KEY `idx_exam_id` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生名单表';

-- ============================================================
-- 4. 登录IP绑定表
-- ============================================================
DROP TABLE IF EXISTS `login_bind`;
CREATE TABLE `login_bind` (
                              `id` INT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                              `exam_id` INT NOT NULL COMMENT '考试ID',
                              `student_id` INT NOT NULL COMMENT '学生ID',
                              `ip_address` VARCHAR(50) NOT NULL COMMENT '绑定的IP地址',
                              `login_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_exam_ip` (`exam_id`, `ip_address`),
                              UNIQUE KEY `uk_exam_student` (`exam_id`, `student_id`),
                              KEY `idx_exam_id` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录IP绑定表';

-- ============================================================
-- 5. 提交记录表
-- ============================================================
DROP TABLE IF EXISTS `submission`;
CREATE TABLE `submission` (
                              `id` INT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                              `exam_id` INT NOT NULL COMMENT '考试ID',
                              `student_id` INT NOT NULL COMMENT '学生ID',
                              `file_name` VARCHAR(255) NOT NULL COMMENT '提交文件名',
                              `file_size` BIGINT NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
                              `submit_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后提交时间',
                              `ip_address` VARCHAR(50) DEFAULT NULL COMMENT '提交IP',
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `uk_exam_student` (`exam_id`, `student_id`),
                              KEY `idx_exam_id` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提交记录表';

-- ============================================================
-- 6. 通知表
-- ============================================================
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
                          `id` INT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                          `exam_id` INT NOT NULL COMMENT '考试ID',
                          `teacher_id` INT NOT NULL COMMENT '发布教师ID',
                          `content` VARCHAR(500) NOT NULL COMMENT '通知内容',
                          `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
                          PRIMARY KEY (`id`),
                          KEY `idx_exam_id` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考试通知表';

-- ============================================================
-- 7. 系统配置表
-- ============================================================
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config` (
                                 `config_key` VARCHAR(50) NOT NULL COMMENT '配置键',
                                 `config_value` VARCHAR(255) NOT NULL COMMENT '配置值',
                                 `description` VARCHAR(200) DEFAULT NULL COMMENT '配置说明',
                                 `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 PRIMARY KEY (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 初始化默认配置
INSERT INTO `system_config` (`config_key`, `config_value`, `description`) VALUES
                                                                              ('manual_open_threshold', '15', '手动开启考试允许的时间偏差（分钟）'),
                                                                              ('page_size', '10', '分页查询每页记录数'),
                                                                              ('upload_max_size', '52428800', '学生上传文件最大字节数（默认50MB）'),
                                                                              ('upload_min_size', '0', '学生上传文件最小字节数'),
                                                                              ('allow_teacher_clean', '0', '是否允许教师清理考试：0-否 1-是'),
                                                                              ('timer_interval', '60', '定时任务检查周期（秒）');