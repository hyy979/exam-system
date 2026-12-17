# Issue #44 性能测试脚本（JMeter 5.6.3）

## 文件说明

| 文件 | 场景 | 关键参数 |
|---|---|---|
| `student_submit_200.jmx` | 200 并发学生提交答卷：`POST /api/student/login` → `POST /api/student/enterExam` → `POST /api/student/submit`（multipart，字段名 `file`），提交前有集合点（groupSize=200） | `-Jthreads=200 -Jramp=10 -Jloops=1` |
| `student_online_500.jmx` | 500 在线学生各持 session，只请求 `GET /api/student/myExams`，ramp-up 60 秒，思考时间 20 秒 | `-Jthreads=500 -Jramp=60 -Jloops=10` |
| `teacher_monitor_50.jmx` | 50 并发教师查看考中监控：`POST /api/login` → `GET /api/exam/monitor?examId=xx` | `-Jthreads=50 -Jramp=10 -Jloops=10` |
| `answer.txt` | `student_submit_200.jmx` 上传的示例答卷 | — |
| `students_template.csv` | 学生名单格式模板（两列：`studentNo,name`，正式压测前替换为库中 200 名学生） | — |

> 接口口径说明：issue #44 正文要求 500 在线访问 `/api/student/myExams`；组长评论中写的是 `/api/exam/list`，但 LoginFilter 只允许教师/管理员访问 `/api/exam/*`，学生 session 请求会返回 403。脚本按 issue 正文使用 `/api/student/myExams`，压测前请与组长确认。

## 运行前准备

1. 服务器部署含 `exam.perf.skipIpBind` 开关的 war（`StudentEnterExamServlet` 绑定校验前读取 `-Dexam.perf.skipIpBind=true`）。
2. 压测期间在服务器 Tomcat 启动参数（`/opt/tomcat/bin/setenv.sh`）临时追加 `-Dexam.perf.skipIpBind=true` 并重启；压测结束后务必删除该参数并重启，恢复 IP 绑定校验。
3. 准备已开启的测试考试（记下 `examId`）并导入 200 名学生；从数据库导出名单生成 `students.csv`（UTF-8，第一行表头 `studentNo,name`，共 200 条数据）：

   ```bash
   mysql -uexam -p exam_system --default-character-set=utf8mb4 -N \
     -e "SELECT CONCAT(student_no, ',', name) FROM student WHERE exam_id = <ID> ORDER BY id;" > body.txt
   wc -l body.txt   # 必须是 200
   (echo "studentNo,name"; cat body.txt) > students.csv
   ```

## 小规模冒烟

```powershell
$JM = "D:\DownloadInstall\apache-jmeter-5.6.3\bin\jmeter.bat"
cd D:\data\IdeaProjects\ExamSystem\perf
# 教师监控 2 线程试跑
& $JM -n -t teacher_monitor_50.jmx -Jhost=<服务器IP> -Jport=8080 -JexamId=<考试ID> -JteacherUser=<账号> -JteacherPass=<密码> -Jthreads=2 -Jramp=1 -Jloops=1 -l smoke_monitor.jtl -e -o report_smoke_monitor
# 500 在线 2 线程试跑
& $JM -n -t student_online_500.jmx -Jhost=<服务器IP> -Jport=8080 -JexamId=<考试ID> -Jthreads=2 -Jramp=1 -Jloops=1 -l smoke_online.jtl -e -o report_smoke_online
```

`student_submit_200.jmx` 的集合点 groupSize 固定为 200，小流量冒烟时先在 JMeter GUI 中临时改为 2，确认链路通过后再改回 200 保存。

## 正式压测（每轮替换 R1/R2/R3）

```powershell
# 场景 B：200 并发提交答卷
& $JM -n -t student_submit_200.jmx -Jhost=<IP> -Jport=8080 -JexamId=<ID> -Jthreads=200 -Jramp=10 -Jloops=1 -l result_submit_200_R1.jtl -e -o report_submit_200_R1
# 500 在线场景
& $JM -n -t student_online_500.jmx -Jhost=<IP> -Jport=8080 -JexamId=<ID> -Jthreads=500 -Jramp=60 -Jloops=10 -l result_online_500_R1.jtl -e -o report_online_500_R1
# 教师考中监控
& $JM -n -t teacher_monitor_50.jmx -Jhost=<IP> -Jport=8080 -JexamId=<ID> -JteacherUser=<账号> -JteacherPass=<密码> -Jthreads=50 -Jramp=10 -Jloops=10 -l result_monitor_50_R1.jtl -e -o report_monitor_50_R1
```

三轮变量：R1 当前版本（无连接池，预期撞 `Too many connections`）→ R2 加 HikariCP → R3 再加 Tomcat `maxThreads=400`。每轮之间清空该测试考试的 `submission` 记录和上传目录 `<upload>/<examId>/`，保证起点一致。结果看各 `report_*/index.html` 的 Average、90th/95th pct、Throughput、Error %。

## 压测过程中服务器侧采集

```bash
top -b -n 1 | head -20
mysql -uroot -p -e "SHOW GLOBAL STATUS LIKE 'Threads_connected'; SHOW GLOBAL STATUS LIKE 'Max_used_connections';"
mysql -uexam -p exam_system -e "SELECT COUNT(*) FROM submission WHERE exam_id=<ID>;"
find /opt/exam_data/upload/<ID> -type f | wc -l
```

记录 submission 表条数、上传目录文件数与 JMeter 成功提交数是否一致；压测后恢复 IP 绑定校验并重启 Tomcat。