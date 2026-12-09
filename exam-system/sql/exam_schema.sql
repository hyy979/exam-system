/*
 Navicat Premium Dump SQL

 Source Server         : MySQL80
 Source Server Type    : MySQL
 Source Server Version : 80044 (8.0.44)
 Source Host           : localhost:3306
 Source Schema         : exam_system

 Target Server Type    : MySQL
 Target Server Version : 80044 (8.0.44)
 File Encoding         : 65001

 Date: 01/12/2026 15:20:45
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for exam
-- ----------------------------
DROP TABLE IF EXISTS `exam`;
CREATE TABLE `exam`  (
                         `id` int NOT NULL AUTO_INCREMENT COMMENT '考试ID',
                         `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '考试名称',
                         `start_time` datetime NOT NULL COMMENT '预定开始时间',
                         `auto_start` tinyint NOT NULL DEFAULT 0 COMMENT '是否自动开启：0-否 1-是',
                         `duration` int NULL DEFAULT NULL COMMENT '考试时长（分钟）',
                         `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态：0-未开始 1-进行中 2-已结束 3-已清理',
                         `creator_id` int NOT NULL COMMENT '创建者（教师ID）',
                         `paper_file` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '试卷文件路径',
                         `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '考试说明',
                         `actual_start_time` datetime NULL DEFAULT NULL COMMENT '实际开启时间',
                         `actual_end_time` datetime NULL DEFAULT NULL COMMENT '实际结束时间',
                         `paper_downloaded` tinyint NULL DEFAULT 0 COMMENT '试卷是否已下载 0-否 1-是',
                         `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                         PRIMARY KEY (`id`) USING BTREE,
                         INDEX `idx_creator`(`creator_id` ASC) USING BTREE,
                         INDEX `idx_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '考试表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of exam
-- ----------------------------

-- ----------------------------
-- Table structure for login_bind
-- ----------------------------
DROP TABLE IF EXISTS `login_bind`;
CREATE TABLE `login_bind`  (
                               `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                               `exam_id` int NOT NULL COMMENT '考试ID',
                               `student_id` int NOT NULL COMMENT '学生ID',
                               `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '绑定的IP地址',
                               `login_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
                               PRIMARY KEY (`id`) USING BTREE,
                               UNIQUE INDEX `uk_exam_ip`(`exam_id` ASC, `ip_address` ASC) USING BTREE,
                               UNIQUE INDEX `uk_exam_student`(`exam_id` ASC, `student_id` ASC) USING BTREE,
                               INDEX `idx_exam_id`(`exam_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '登录IP绑定表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of login_bind
-- ----------------------------

-- ----------------------------
-- Table structure for notice
-- ----------------------------
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice`  (
                           `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                           `exam_id` int NOT NULL COMMENT '考试ID',
                           `teacher_id` int NOT NULL COMMENT '发布教师ID',
                           `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知内容',
                           `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
                           PRIMARY KEY (`id`) USING BTREE,
                           INDEX `idx_exam_id`(`exam_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '考试通知表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notice
-- ----------------------------

-- ----------------------------
-- Table structure for student
-- ----------------------------
DROP TABLE IF EXISTS `student`;
CREATE TABLE `student`  (
                            `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                            `exam_id` int NOT NULL COMMENT '所属考试ID',
                            `student_no` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '学号',
                            `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '姓名',
                            `class_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '班级',
                            `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导入时间',
                            PRIMARY KEY (`id`) USING BTREE,
                            UNIQUE INDEX `uk_exam_student`(`exam_id` ASC, `student_no` ASC) USING BTREE,
                            INDEX `idx_exam_id`(`exam_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '学生名单表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of student
-- ----------------------------

-- ----------------------------
-- Table structure for submission
-- ----------------------------
DROP TABLE IF EXISTS `submission`;
CREATE TABLE `submission`  (
                               `id` int NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                               `exam_id` int NOT NULL COMMENT '考试ID',
                               `student_id` int NOT NULL COMMENT '学生ID',
                               `file_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '提交文件名',
                               `file_size` bigint NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
                               `submit_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后提交时间',
                               `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '提交IP',
                               `score` decimal(5, 1) NULL DEFAULT NULL COMMENT '成绩，NULL 表示未批改',
                               PRIMARY KEY (`id`) USING BTREE,
                               UNIQUE INDEX `uk_exam_student`(`exam_id` ASC, `student_id` ASC) USING BTREE,
                               INDEX `idx_exam_id`(`exam_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '提交记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of submission
-- ----------------------------

-- ----------------------------
-- Table structure for system_config
-- ----------------------------
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config`  (
                                  `config_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键',
                                  `config_value` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置值',
                                  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '配置说明',
                                  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                  PRIMARY KEY (`config_key`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of system_config
-- ----------------------------
INSERT INTO `system_config` VALUES ('allow_teacher_clean', '0', '是否允许教师清理考试：0-否 1-是', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('manual_open_threshold', '15', '手动开启考试允许的时间偏差（分钟）', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('page_size', '10', '分页查询每页记录数', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('timer_interval', '60', '定时任务检查周期（秒）', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('upload_max_size', '52428800', '学生上传文件最大字节数（默认50MB）', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('upload_min_size', '0', '学生上传文件最小字节数', '2026-11-03 17:18:54');
INSERT INTO `system_config` VALUES ('notice_keep_minutes', '120', '通知保留时长（分钟）', NOW());

-- ----------------------------
-- Table structure for user
-- ----------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`  (
                         `id` int NOT NULL AUTO_INCREMENT COMMENT '用户ID',
                         `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '登录用户名/工号',
                         `password` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '密码（MD5加密）',
                         `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '真实姓名',
                         `role` tinyint NOT NULL DEFAULT 2 COMMENT '角色：1-管理员 2-教师（学生不入本表，会话中临时 role=3）',
                         `is_admin` tinyint NOT NULL DEFAULT 0 COMMENT '是否管理员：0-否 1-是',
                         `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                         `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                         PRIMARY KEY (`id`) USING BTREE,
                         UNIQUE INDEX `uk_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user
-- ----------------------------
INSERT INTO `user` VALUES (1, 'admin', '21232f297a57a5a743894a0e4a801fc3', '系统管理员', 1, 1, '2026-11-10 15:16:06', '2026-11-10 17:30:57');

SET FOREIGN_KEY_CHECKS = 1;
