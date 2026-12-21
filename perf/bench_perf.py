# -*- coding: utf-8 -*-
"""
上机考试管理系统 性能测试脚本
对应指导书 3.1(4) 性能要求：
  · 单次考试支持 500 以上在线用户
  · 200 以上用户并发提交答案时能够正确提交

场景一  500 用户同时在线：500 个已登录学生会话持续访问「我的考试」列表，持续 60 秒
场景二  200 用户并发提交答案：200 名学生同时向提交接口上传答卷文件
只用 Python 标准库，无第三方依赖。
"""
import argparse
import http.cookiejar
import io
import json
import os
import statistics
import sys
import threading
import time
import urllib.parse
import urllib.request
import uuid

BASE = "http://localhost:8081/exam-system"
EXAM_ID = 67


def make_opener():
    cj = http.cookiejar.CookieJar()
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cj))


def student_login(op, no, name, retry=3):
    last = "未执行"
    for _ in range(retry):
        try:
            data = urllib.parse.urlencode({"studentNo": no, "name": name}).encode()
            req = urllib.request.Request(
                BASE + "/api/student/login",
                data=data,
                headers={"Content-Type": "application/x-www-form-urlencoded"},
            )
            with op.open(req, timeout=60) as r:
                body = json.loads(r.read().decode("utf-8"))
            if body.get("code") == 200:
                return True, "ok"
            last = "业务码 %s: %s" % (body.get("code"), body.get("msg"))
        except Exception as e:
            last = type(e).__name__ + ": " + str(e)[:60]
        time.sleep(1)
    return False, last


def submit_answer(op, exam_id, content=b"answer"):
    boundary = "----bench" + uuid.uuid4().hex
    parts = []
    parts.append(("--" + boundary + "\r\n").encode())
    parts.append('Content-Disposition: form-data; name="file"; filename="答案.txt"\r\n'.encode())
    parts.append(b"Content-Type: text/plain\r\n\r\n")
    parts.append(content)
    parts.append(("\r\n--" + boundary + "--\r\n").encode())
    body = b"".join(parts)
    req = urllib.request.Request(
        "%s/api/student/submit?examId=%d" % (BASE, exam_id),
        data=body,
        headers={"Content-Type": "multipart/form-data; boundary=" + boundary},
    )
    with op.open(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8"))


def pct(vals, p):
    if not vals:
        return 0.0
    s = sorted(vals)
    k = max(0, min(len(s) - 1, int(round((p / 100.0) * (len(s) - 1)))))
    return s[k]


def summarize(name, latencies, errors, wall):
    total = len(latencies) + len(errors)
    qps = total / wall if wall > 0 else 0
    print()
    print("[%s]" % name)
    print("  请求总数 %d | 成功 %d | 失败 %d | 持续 %.1f 秒 | 吞吐 %.1f 请求/秒"
          % (total, len(latencies), len(errors), wall, qps))
    if latencies:
        print("  响应时间 平均 %.1f ms | P50 %.1f ms | P95 %.1f ms | 最大 %.1f ms"
              % (statistics.mean(latencies), pct(latencies, 50), pct(latencies, 95), max(latencies)))
    if errors:
        from collections import Counter
        for msg, n in Counter(errors).most_common(5):
            print("  失败样例 x%d : %s" % (n, msg))
    return {"total": total, "ok": len(latencies), "fail": len(errors), "qps": qps,
            "avg": statistics.mean(latencies) if latencies else 0,
            "p50": pct(latencies, 50), "p95": pct(latencies, 95),
            "max": max(latencies) if latencies else 0}


def scenario_online(users, seconds):
    print("=" * 78)
    print("场景一  500 用户同时在线    并发会话 %d，持续 %d 秒，目标接口 GET /api/student/myExams"
          % (users, seconds))
    print("=" * 78)
    ops, ok_login = [], 0
    t0 = time.time()
    for i in range(1, users + 1):
        op = make_opener()
        ok, msg = student_login(op, "9900%03d" % i, "学生%03d" % i)
        if ok:
            ok_login += 1
            ops.append(op)
        else:
            print("  会话 %d 登录失败：%s" % (i, msg))
    print("  登录完成：%d / %d 个会话就绪，用时 %.1f 秒" % (ok_login, users, time.time() - t0))

    lat, err = [], []
    stop = time.time() + seconds
    lock = threading.Lock()

    def worker(op):
        local_l, local_e = [], []
        while time.time() < stop:
            t = time.time()
            try:
                with op.open(BASE + "/api/student/myExams", timeout=30) as r:
                    r.read()
                    if r.status != 200:
                        local_e.append("HTTP %d" % r.status)
                    else:
                        local_l.append((time.time() - t) * 1000)
            except Exception as e:
                local_e.append(type(e).__name__ + ": " + str(e)[:60])
        with lock:
            lat.extend(local_l)
            err.extend(local_e)

    threads = [threading.Thread(target=worker, args=(op,)) for op in ops]
    t1 = time.time()
    for th in threads:
        th.start()
    for th in threads:
        th.join()
    wall = time.time() - t1
    return summarize("场景一结果：%d 会话在线持续访问" % len(ops), lat, err, wall)


def scenario_submit(users):
    print()
    print("=" * 78)
    print("场景二  200 用户并发提交答案    并发学生 %d，同时 POST /api/student/submit?examId=%d"
          % (users, EXAM_ID))
    print("=" * 78)
    items = []
    for i in range(1, users + 1):
        op = make_opener()
        ok, msg = student_login(op, "9900%03d" % i, "学生%03d" % i)
        if ok:
            items.append((i, op))
        else:
            print("  学生 %d 登录失败：%s" % (i, msg))
    print("  登录完成：%d / %d 名学生就绪" % (len(items), users))

    lat, err = [], []
    lock = threading.Lock()
    barrier = threading.Barrier(len(items))
    payload = ("这是一份用于并发提交测试的答卷文件。" * 40).encode("utf-8")

    def worker(idx, op):
        try:
            barrier.wait(timeout=60)
        except Exception:
            pass
        t = time.time()
        try:
            body = submit_answer(op, EXAM_ID, payload)
            ms = (time.time() - t) * 1000
            with lock:
                if body.get("code") == 200:
                    lat.append(ms)
                else:
                    err.append("业务码 %s: %s" % (body.get("code"), body.get("msg")))
        except Exception as e:
            with lock:
                err.append(type(e).__name__ + ": " + str(e)[:60])

    threads = [threading.Thread(target=worker, args=(i, op)) for i, op in items]
    t1 = time.time()
    for th in threads:
        th.start()
    for th in threads:
        th.join()
    wall = time.time() - t1
    return summarize("场景二结果：%d 名学生同时提交答卷" % len(items), lat, err, wall)


def main():
    global BASE, EXAM_ID
    ap = argparse.ArgumentParser()
    ap.add_argument("--users", type=int, default=500)
    ap.add_argument("--submit-users", type=int, default=200)
    ap.add_argument("--seconds", type=int, default=60)
    ap.add_argument("--base", default=BASE)
    ap.add_argument("--exam-id", type=int, default=EXAM_ID)
    a = ap.parse_args()
    BASE, EXAM_ID = a.base, a.exam_id

    print("上机考试管理系统  性能测试")
    print("被测地址 %s   测试时间 %s" % (BASE, time.strftime("%Y-%m-%d %H:%M:%S")))
    print("运行环境 Windows 10 + JDK 21 + Tomcat 10.1 + MySQL 8.0，服务端与压测端同机")

    r1 = scenario_online(a.users, a.seconds)
    print()
    print("  场景一结束，等待 15 秒让服务端连接释放，再开始场景二 ...")
    time.sleep(15)
    r2 = scenario_submit(a.submit_users)

    print()
    print("=" * 78)
    print("汇总")
    print("=" * 78)
    print("  指导书要求①  500 以上在线用户      实测 %d 会话在线 %.0f 秒，成功请求 %d，失败 %d"
          % (a.users, a.seconds, r1["ok"], r1["fail"]))
    print("  指导书要求②  200 以上并发提交答案  实测 %d 名同时提交，成功 %d，失败 %d，平均 %.1f ms"
          % (a.submit_users, r2["ok"], r2["fail"], r2["avg"]))
    verdict = "均达标" if r1["fail"] == 0 and r2["fail"] == 0 and r2["ok"] >= a.submit_users else "存在失败，未达标"
    print("  结论：%s" % verdict)
    print()
    print("  提示：提交结果需与数据库 submission 表记录数核对，确认无数据丢失")


if __name__ == "__main__":
    main()