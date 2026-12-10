# 上机考试管理系统（exam-system）

面向高校上机考试场景的在线考试管理系统，覆盖考前建考、考中监控、考后成绩统计的完整流程，支持学生、教师、管理员三种角色。

## 技术栈

- JDK 21、Jakarta Servlet 6.0、JSP + JSTL
- MySQL 8.0（utf8mb4）
- Apache Tomcat 10.1
- Maven（war 打包）
- Bootstrap 5、原生 Fetch API
- Log4j2、Apache POI（Excel 名单导入）、Jackson

## 功能概览

- 学生端：学号姓名登录、IP 绑定校验、查看考试列表、进入考试、下载试卷、提交答案、查看成绩
- 教师端：上传试卷、创建与编辑考试、配置考试时间、导入学生名单、手动开启与结束考试、按时间自动开启与结束、查看答卷与成绩
- 管理员端：用户管理、系统配置（定时任务周期、分页大小、上传大小上限等）、公告维护

## 目录结构

```
exam-system/
├── sql/exam_schema.sql          建库建表脚本
├── doc/deploy.md                云服务器部署说明
├── src/main/java/com/henu/exam/ 后端代码（servlet / dao / service / entity / util / listener）
├── src/main/resources/          db.properties.example、log4j2.xml
└── src/main/webapp/             JSP 页面与静态资源
```

## 快速开始（本地）

### 1. 环境要求

JDK 21、Maven 3.8 及以上、MySQL 8.0、Tomcat 10.1

### 2. 获取代码

```bash
git clone https://github.com/hyy979/exam-system.git
cd exam-system
```

Maven 模块在 `exam-system/` 子目录下。

### 3. 初始化数据库

先在 MySQL 中创建库：

```sql
CREATE DATABASE IF NOT EXISTS exam_system
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

再导入表结构：

```bash
mysql -uroot -p exam_system < exam-system/sql/exam_schema.sql
```

### 4. 配置数据库连接

复制 `exam-system/src/main/resources/db.properties.example` 为同目录下的 `db.properties`，按本地环境修改以下配置项：

- `jdbc.driver`：MySQL 驱动类名，保持 `com.mysql.cj.jdbc.Driver`
- `jdbc.url`：数据库地址，需带 `serverTimezone=Asia/Shanghai`
- `jdbc.username` / `jdbc.password`：本地数据库账号与密码
- `upload.base_path`：试卷与答卷的存放目录，本地可填 `./upload`

真实 `db.properties` 已被 `.gitignore` 忽略，不会误提交到仓库。

### 5. 打包

```bash
mvn -f exam-system/pom.xml clean package -DskipTests
```

产物为 `exam-system/target/exam-system.war`。

### 6. 运行

两种方式任选：

- 在 IDEA 中安装 SmartTomcat 插件，Deployment 选择 `exam-system/src/main/webapp`，Context Path 填 `/exam-system`
- 或把 war 放入 Tomcat 的 `webapps` 目录，启动 Tomcat

访问 `http://localhost:8080/exam-system/`。

### 7. 默认账号

- 管理员：`admin / admin`，首次启动时由 `InitAdminListener` 自动写入
- 教师账号：需手工创建，`role` 为 2（密码以 MD5 存储）
- 学生账号：由教师端导入名单生成

## 云服务器部署

完整步骤见 [doc/deploy.md](exam-system/doc/deploy.md)，包含 Ubuntu 环境初始化、时区与 systemd 配置、数据库初始化、war 部署与常见报错排查。

## 协作约定

- 每个任务对应一个 Issue，分支命名 `dev-<姓名拼音>-task<Issue 号>`
- PR 标题格式 `【姓名】任务简述 #Issue号`，正文使用 `Refs #Issue号`，合并后由发起人关闭对应 Issue
- 提交信息使用 `feat` / `fix` / `style` / `docs` / `chore` 前缀

## 项目成员

黄睿颖（组长）、唐彤、师博瞳
