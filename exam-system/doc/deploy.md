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

- AMI 选择 Ubuntu 24.04 LTS（Learner Lab 快速列表中无无后缀的 Ubuntu 22.04，不要选带 SQL Server 的付费镜像）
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
