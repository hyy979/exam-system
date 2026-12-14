# 部署说明（AWS Academy Learner Lab）

本文记录「上机考试管理系统」在 AWS Academy Learner Lab 环境下的完整部署过程，按顺序执行即可从一台空白 Ubuntu 服务器复现可用环境。

## 1. 环境与版本

- 云平台：AWS Academy Learner Lab（课程 191031），区域 us-east-1
- 实例：t3.medium，Ubuntu 24.04 LTS，20 GiB gp3，密钥对 vockey
- JDK：OpenJDK 21（openjdk-21-jdk-headless，21.0.13.1）
- 数据库：MySQL 8.0.46（只监听 127.0.0.1）
- Web 容器：Apache Tomcat 10.1.59，由 systemd 托管
- 应用：exam-system.war，上下文路径 `/exam-system`
- 构建：在本地开发机执行 Maven 打包，服务器只运行，不装 Maven

访问地址：`http://<实例公网IP>:8080/exam-system/`

## 2. 服务器准备

### 2.1 启动实例

在 Learner Lab 中 Start Lab，进入 EC2 控制台创建实例：

- AMI 选择 Ubuntu 24.04 LTS（Learner Lab 快速列表中无后缀的 Ubuntu 22.04，不要选带 SQL Server 的付费镜像）
- 实例类型 t3.medium（2 核 4 GiB；t3.micro / t3.small 内存不足，MySQL 易被 OOM 杀掉）
- 密钥对选择 `vockey`，不要新建
- 存储 20 GiB gp3
- 等待状态检查变为 3/3

### 2.2 安全组

默认只放行 22，需要手动添加应用端口：

- SSH 22，源 0.0.0.0/0
- 自定义 TCP 8080，源 0.0.0.0/0

不放行 3306。8080 对公网开放仅用于课程演示，验收结束后建议收回为指定 IP。

### 2.3 连接服务器

从 Learner Lab 的 AWS Details 面板下载 `labsuser.pem`，Windows 下先修正文件权限：

```powershell
icacls "E:\Students\labsuser.pem" /inheritance:r
icacls "E:\Students\labsuser.pem" /grant:r "$($env:USERNAME):(R)"
```

连接：

```powershell
ssh -i E:\Students\labsuser.pem ubuntu@<公网IP>
```

## 3. 系统初始化

### 3.1 时区

自动开启与结束考试依赖服务器时间，必须先将时区改为东八区：

```bash
sudo timedatectl set-timezone Asia/Shanghai
date
timedatectl | head -5
```

`date` 应显示 `CST`。MySQL 的系统时区在启动时读取，改完系统时区必须重启 MySQL 才会生效：

```bash
sudo systemctl restart mysql
mysql -uexam -p'Exam@2026' -e "SELECT NOW() AS db_now, @@system_time_zone AS db_tz;"
```

`db_tz` 应为 `CST`。

### 3.2 JDK 21

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk-headless
java -version
javac -version
```

必须使用 `-headless`：完整版 `openjdk-21-jdk` 会拉入 GTK 图形依赖链，在 Ubuntu 24.04 上会因 `libcups2t64` 的 404 而中断安装。服务器无图形环境，Tomcat 也不需要这些库。

### 3.3 运行目录

```bash
sudo mkdir -p /opt/exam_data/upload /opt/exam_data/logs
sudo chown -R ubuntu:ubuntu /opt/exam_data
```

上传文件与日志都放在 `/opt/exam_data`，不能放在 `webapps` 下：Tomcat 重部署时会清空 `webapps/exam-system`，里面的数据会一起丢失。

## 4. 安装 Tomcat 10.1

```bash
cd /tmp
wget -O apache-tomcat-10.1.59.tar.gz https://archive.apache.org/dist/tomcat/tomcat-10/v10.1.59/bin/apache-tomcat-10.1.59.tar.gz
sudo tar -xzf /tmp/apache-tomcat-10.1.59.tar.gz -C /opt
sudo mv /opt/apache-tomcat-10.1.59 /opt/tomcat
sudo chown -R ubuntu:ubuntu /opt/tomcat
```

`wget` 不要加 `-q`，否则下载 14 MB 期间没有任何输出，容易误判为卡死。

### 4.1 配置 systemd 开机自启

创建 `/etc/systemd/system/tomcat.service`：

```ini
[Unit]
Description=Apache Tomcat 10.1.59 exam-system
After=network.target mysql.service

[Service]
Type=forking
User=ubuntu
Group=ubuntu
Environment=JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
Environment=CATALINA_HOME=/opt/tomcat
Environment=CATALINA_BASE=/opt/tomcat
Environment=CATALINA_PID=/opt/tomcat/temp/tomcat.pid
Environment=EXAM_LOG_DIR=/opt/exam_data/logs
ExecStart=/opt/tomcat/bin/startup.sh
ExecStop=/opt/tomcat/bin/shutdown.sh
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
```

启用：

```bash
sudo systemctl daemon-reload
sudo systemctl enable tomcat
sudo systemctl start tomcat
systemctl is-active tomcat
```

> 若不使用 systemd 而改用 `setenv.sh`，则在 `/opt/tomcat/bin/setenv.sh` 中写 `export EXAM_LOG_DIR=/opt/exam_data/logs`；该文件不入仓库。两种方式二选一。

配好后实例重启、Lab 会话重新开始，Tomcat 都会自动拉起，不需要手工执行 `startup.sh`。

## 5. 初始化数据库

### 5.1 建库与专用账号

```bash
sudo mysql -e "CREATE DATABASE IF NOT EXISTS exam_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'exam'@'localhost' IDENTIFIED BY 'Exam@2026';
GRANT ALL PRIVILEGES ON exam_system.* TO 'exam'@'localhost';
FLUSH PRIVILEGES;"
```

应用不使用 root 连接数据库。MySQL 默认只监听 `127.0.0.1:3306`，无需改动。

### 5.2 导入表结构

先把 `exam-system/sql/exam_schema.sql` 上传到服务器：

```powershell
scp -i E:\Students\labsuser.pem "E:\Students\Github\exam-system\exam-system\sql\exam_schema.sql" ubuntu@<公网IP>:/tmp/
```

```bash
sudo mysql exam_system < /tmp/exam_schema.sql
mysql -uexam -p'Exam@2026' exam_system -e "SHOW TABLES; SELECT COUNT(*) FROM system_config;"
```

期望 7 张表：`exam`、`login_bind`、`notice`、`student`、`submission`、`system_config`、`user`，`system_config` 有 7 条配置。

## 6. 部署应用

### 6.1 本地打包

在仓库根目录执行：

```powershell
mvn -f exam-system/pom.xml clean package -DskipTests
```

产物：`exam-system/target/exam-system.war`，约 13.6 MB。`pom.xml` 中已配置 `<finalName>exam-system</finalName>`，包名与上下文路径固定。

### 6.2 上传并解压

```powershell
scp -i E:\Students\labsuser.pem "E:\Students\Github\exam-system\exam-system\target\exam-system.war" ubuntu@<公网IP>:/tmp/
```

```bash
sudo systemctl stop tomcat
rm -rf /opt/tomcat/webapps/exam-system /opt/tomcat/webapps/exam-system.war
mkdir -p /opt/tomcat/webapps/exam-system
cd /opt/tomcat/webapps/exam-system && jar xf /tmp/exam-system.war
```

服务器未预装 `unzip`，用 JDK 自带的 `jar xf` 解压即可。

### 6.3 写入生产配置

真实 `db.properties` 不提交仓库（仅提交 `db.properties.example`，已在 `.gitignore` 中忽略真实配置），服务器上单独写入：

```bash
printf 'jdbc.driver=com.mysql.cj.jdbc.Driver\njdbc.url=jdbc:mysql://localhost:3306/exam_system?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true\njdbc.username=exam\njdbc.password=Exam@2026\nupload.base_path=/opt/exam_data/upload\n' > /opt/tomcat/webapps/exam-system/WEB-INF/classes/db.properties
cat /opt/tomcat/webapps/exam-system/WEB-INF/classes/db.properties
```

打包后的 war 内会带入开发机的 `db.properties`（指向 localhost 与本地密码），必须覆盖，否则应用连不上服务器数据库。

日志目录由环境变量 `EXAM_LOG_DIR` 指定，**不需要修改 war 内的 `log4j2.xml`**：

- 已在 4.1 的 `tomcat.service` 中配置 `Environment=EXAM_LOG_DIR=/opt/exam_data/logs`；
- 应用启动后日志写入 `/opt/exam_data/logs/app.log`；
- 未设置该变量时，`log4j2.xml` 回落到 Tomcat 基目录下的 `logs` 目录（本地开发默认行为）；
- 重新部署覆盖 `webapps/exam-system` 时，日志在 `/opt/exam_data/logs`，不会被一起删掉。

### 6.4 启动与验证

```bash
sudo systemctl start tomcat
sleep 10
tail -30 /opt/tomcat/logs/catalina.out
curl -I http://localhost:8080/exam-system/
```

启动日志关键行：

```
com.henu.exam.servlet.InitAdminListener - 项目启动成功，默认管理员初始化完成 (账号: admin)
com.henu.exam.listener.ExamAutoTaskListener - 考试定时任务已启动
Server startup in [3253] milliseconds
```

`curl` 期望返回 `HTTP/1.1 200`。浏览器访问 `http://<公网IP>:8080/exam-system/`，应看到学生登录页，顶部可切换教师登录与管理员登录。

## 7. 账号说明

- 管理员：`admin / admin`，由 `InitAdminListener` 在首次启动时自动写入
- 数据库账号：`exam / Exam@2026`，仅本机可连
- 教师账号：schema 中不预置，需手工插入（`role=2` 为教师，`role=1` 为管理员，密码存 MD5）

```bash
mysql -uexam -p'Exam@2026' exam_system -e "INSERT INTO user (username, password, name, role, is_admin) VALUES ('teacher01', 'e10adc3949ba59abbe56e057f20f883e', '张晓老师', 2, 0);"
```

上例密码为 `123456` 的 MD5 值，仅用于演示，正式使用前请登录后修改。

## 8. 启停与日常维护

- 启动 Tomcat：`sudo systemctl start tomcat`
- 停止 Tomcat：`sudo systemctl stop tomcat`
- 重启 Tomcat：`sudo systemctl restart tomcat`
- 查看状态：`systemctl status tomcat`
- 应用日志：`/opt/exam_data/logs/app.log`
- 容器日志：`/opt/tomcat/logs/catalina.out`
- 上传文件：`/opt/exam_data/upload`

## 9. 常见问题

- **Learner Lab 会话结束**：资源保留但实例停机，下次 Start Lab 后公网 IP 会变化，SSH 与访问地址都要换成新 IP；Tomcat 由 systemd 自动启动。
- **安装 JDK 报 `libcups2t64` 404**：改用 `openjdk-21-jdk-headless`。
- **`unzip: command not found`**：用 `jar xf` 解压，或 `sudo apt install -y unzip`。
- **页面 500 或白屏**：查看 `/opt/tomcat/logs/catalina.out` 与 `/opt/tomcat/logs/localhost.<日期>.log`，多数是 `db.properties` 未覆盖或账号密码不一致。
- **`Access denied for user 'exam'@'localhost'`**：核对 `db.properties` 中的用户名密码与建库时是否一致。
- **考试开启时间比预期晚 8 小时**：服务器时区仍为 UTC，按 3.1 节改为 `Asia/Shanghai` 并重启 MySQL。
- **日志文件找不到**：日志目录由环境变量 `EXAM_LOG_DIR` 指定（服务器为 `/opt/exam_data/logs`），未设置时回落到 `catalina.base/logs`。检查 4.1 的 `tomcat.service` 是否带了 `EXAM_LOG_DIR`，以及 `/opt/exam_data/logs` 目录 Tomcat 用户是否可写。
- **上传文件 413**：请求体超过 Tomcat 限制，需在 `conf/server.xml` 的 Connector 上调整 `maxPostSize` / `maxSwallowSize`。
- **中文乱码**：确认库与表字符集为 `utf8mb4`，且 `jdbc.url` 带 `characterEncoding=utf8`。
- **不能点 Reset Lab**：会重置整个环境并删除实例，只能 End Lab。
