<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<style>
    .hero{
        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
        border-radius: 20px;
        padding: 36px 40px;
        color: #fff;
        box-shadow: 0 12px 36px rgba(102, 126, 234, 0.28);
        position: relative;
        overflow: hidden;
    }
    .hero::after{
        content: "";
        position: absolute;
        right: -60px; top: -60px;
        width: 220px; height: 220px;
        border-radius: 50%;
        background: rgba(255, 255, 255, 0.12);
    }
    .hero-title{ font-size: 30px; font-weight: 600; letter-spacing: 1px; }
    .hero-sub{ font-size: 15px; opacity: .88; margin-top: 8px; }

    .metrics{ display: flex; gap: 48px; margin-top: 26px; position: relative; z-index: 1; }
    .metric-num{ font-size: 26px; font-weight: 600; line-height: 1.2; }
    .metric-label{ font-size: 13px; opacity: .8; margin-top: 2px; }

    .action-card{
        background: #fff;
        border-radius: 18px;
        padding: 30px 28px 26px;
        height: 100%;
        display: flex;
        flex-direction: column;
        box-shadow: 0 8px 28px rgba(102, 126, 234, 0.10);
        border: 1px solid #eef0ff;
        transition: all .3s ease;
    }
    .action-card:hover{
        transform: translateY(-4px);
        box-shadow: 0 16px 40px rgba(102, 126, 234, 0.20);
        border-color: #ddd8ff;
    }
    .action-icon{
        width: 52px; height: 52px;
        border-radius: 14px;
        display: flex; align-items: center; justify-content: center;
        margin-bottom: 20px;
        background: linear-gradient(135deg, #eef0ff, #e5e0ff);
        color: #6366f1;
    }
    .action-title{ font-size: 18px; font-weight: 600; color: #1f2937; }
    .action-desc{ font-size: 13.5px; color: #6b7280; line-height: 1.9; margin-top: 10px; flex: 1; }
    .action-link{
        display: inline-flex; align-items: center; gap: 6px;
        margin-top: 22px;
        font-size: 14px; font-weight: 500;
        color: #6366f1; text-decoration: none;
    }
    .action-link:hover{ color: #764ba2; }
    .action-pending{
        display: inline-flex; align-items: center; gap: 6px;
        margin-top: 22px;
        font-size: 13px;
        color: #9ca3af;
    }
    .section-label{
        font-size: 15px; font-weight: 600; color: #4b5563;
        margin: 34px 0 16px; padding-left: 12px;
        border-left: 4px solid #6366f1;
        line-height: 1;
    }

    .btn-quick{
        display: inline-flex; align-items: center; justify-content: center;
        min-width: 118px; padding: 10px 24px;
        border-radius: 10px;
        border: 1px solid #d8dcff;
        background: #fff;
        color: #6366f1;
        font-size: 14px; font-weight: 500; letter-spacing: 0.5px;
        text-decoration: none;
        transition: all .25s ease;
    }
    .btn-quick:hover{
        border-color: #6366f1;
        background: #f7f8ff;
        color: #6366f1;
        box-shadow: 0 4px 14px rgba(99, 102, 241, .18);
    }
    .quick-actions{ display: flex; gap: 12px; flex-wrap: wrap; }
</style>

<div class="hero">
    <div class="hero-title">教师工作台</div>
    <div class="hero-sub">考前、考中、考后一站式管理，随时掌握考试进度</div>
    <div class="metrics">
        <div>
            <div class="metric-num" id="metricTotal">—</div>
            <div class="metric-label">全部考试</div>
        </div>
        <div>
            <div class="metric-num" id="metricRunning">—</div>
            <div class="metric-label">进行中</div>
        </div>
        <div>
            <div class="metric-num" id="metricWaiting">—</div>
            <div class="metric-label">待发布</div>
        </div>
    </div>
</div>

<div class="section-label">功能入口</div>

<div class="row g-4">
    <div class="col-md-4">
        <div class="action-card">
            <div class="action-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path>
                    <polyline points="14 2 14 8 20 8"></polyline>
                    <line x1="9" y1="15" x2="15" y2="15"></line>
                    <line x1="9" y1="19" x2="13" y2="19"></line>
                </svg>
            </div>
            <div class="action-title">考前管理</div>
            <div class="action-desc">创建考试、维护考试基本信息，配置考试时间与试卷内容</div>
            <a href="teacher_exam_list.jsp" class="action-link">
                进入管理
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <line x1="5" y1="12" x2="19" y2="12"></line>
                    <polyline points="12 5 19 12 12 19"></polyline>
                </svg>
            </a>
        </div>
    </div>

    <div class="col-md-4">
        <div class="action-card">
            <div class="action-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <circle cx="12" cy="12" r="9"></circle>
                    <polyline points="12 7 12 12 15 14"></polyline>
                </svg>
            </div>
            <div class="action-title">考中管理</div>
            <div class="action-desc">查看进行中的考试，监控考生答题状态与考试异常情况</div>
            <a href="teacher_exam_monitor.jsp" class="action-link">
                进入管理
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <line x1="5" y1="12" x2="19" y2="12"></line>
                    <polyline points="12 5 19 12 12 19"></polyline>
                </svg>
            </a>
        </div>
    </div>

    <div class="col-md-4">
        <div class="action-card">
            <div class="action-icon">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <line x1="18" y1="20" x2="18" y2="10"></line>
                    <line x1="12" y1="20" x2="12" y2="4"></line>
                    <line x1="6" y1="20" x2="6" y2="14"></line>
                </svg>
            </div>
            <div class="action-title">考后管理</div>
            <div class="action-desc">成绩统计与试卷分析，导出考试结果与答题明细</div>
            <a href="teacher_after_exam.jsp" class="action-link">
                进入管理
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                    <line x1="5" y1="12" x2="19" y2="12"></line>
                    <polyline points="12 5 19 12 12 19"></polyline>
                </svg>
            </a>
        </div>
    </div>
</div>

<div class="section-label">快捷操作</div>

<div class="card">
    <div class="card-body d-flex flex-wrap justify-content-between align-items-center" style="padding:24px 30px;">
        <div>
            <div style="font-size:15px;font-weight:500;color:#1f2937;">新建考试 / 查看考试列表</div>
            <div class="text-muted" style="font-size:13px;margin-top:4px;">直接创建一场考试，或进入列表维护已有考试</div>
        </div>
        <div class="quick-actions mt-3 mt-md-0">
            <a href="teacher_exam_list.jsp" class="btn-quick">考试列表</a>
            <a href="teacher_exam_edit.jsp" class="btn-quick">新建考试</a>
        </div>
    </div>
</div>

<script>
(function () {
    var CTX = '<%= request.getContextPath() %>';
    fetch(CTX + '/api/exam/list', { credentials: 'same-origin' }).then(function (r) {
        if (r.status === 401 || r.status === 403) {
            location.href = CTX + '/teacher_login.jsp';
            throw new Error('noauth');
        }
        return r.json();
    }).then(function (res) {
        if (!res || res.code !== 200) {
            return;
        }
        // 统计已下沉到 ExamListServlet + ExamDao.countByStatus（#70）
        var s = res.summary;
        if (!s) {
            // 兜底：后端未返回 summary 时按 data 现算，避免页面空着
            var list = res.data || [];
            var running = 0, waiting = 0;
            list.forEach(function (e) {
                if (e.status === 1) running++;
                else if (e.status === 0) waiting++;
            });
            s = { total: list.length, running: running, waiting: waiting };
        }
        document.getElementById('metricTotal').innerText = s.total;
        document.getElementById('metricRunning').innerText = s.running;
        document.getElementById('metricWaiting').innerText = s.waiting;
    }).catch(function () { });
})();
</script>
