<style>
    .page-title-bar{ display:flex; align-items:center; gap:18px; margin:22px 0 18px; }
    .page-avatar{
        width:64px; height:64px; border-radius:50%;
        background:linear-gradient(135deg,#667eea,#764ba2);
        color:#fff; box-shadow:0 8px 20px rgba(102,126,234,.30);
        display:flex; align-items:center; justify-content:center;
        font-size:30px; flex:none;
    }
    .page-title{ font-size:30px; font-weight:700; color:#1f2937; letter-spacing:1px; }
    .page-title .sub{ font-size:13px; font-weight:400; color:#8f96b3; letter-spacing:0; margin-top:6px; }

    .panel{
        background:linear-gradient(135deg,#ffffff 0%,#f7f8ff 100%);
        border:1px solid #e6eaff;
        border-radius:14px; padding:22px 26px; margin-bottom:24px;
        box-shadow:0 10px 26px rgba(102,126,234,.10);
    }
    .panel-title{ font-size:16px; font-weight:700; color:#3f4a6b; margin-bottom:14px; }
    .panel-note{ font-size:13px; color:#7b83a3; line-height:1.9; }

    .flat-table{ width:100%; border-collapse:collapse; background:#fff; border-radius:10px; overflow:hidden; }
    .flat-table th{
        background:#eef1ff; border:1px solid #e6eaff; color:#4b5575;
        font-size:14px; font-weight:600; padding:11px 14px; text-align:left; white-space:nowrap;
    }
    .flat-table td{
        border:1px solid #edf0ff; color:#1f2937; font-size:14px;
        padding:11px 14px; vertical-align:middle; background:#fff;
    }
    .flat-table td.center, .flat-table th.center{ text-align:center; }
    .flat-table .empty-tip{ text-align:center; color:#9ca3af; font-size:13.5px; padding:22px 0; }

    .btn-blue{
        display:inline-block; padding:9px 24px; border-radius:10px; border:none;
        background:linear-gradient(135deg,#667eea,#764ba2); color:#fff; font-size:14px;
        cursor:pointer; text-decoration:none; box-shadow:0 6px 16px rgba(102,126,234,.26);
    }
    .btn-blue:hover{ color:#fff; filter:brightness(1.05); }
    .btn-plain{
        display:inline-block; padding:8px 22px; border-radius:10px;
        border:1px solid #d9dcff; background:#fff; color:#5b63d3; font-size:14px; cursor:pointer; text-decoration:none;
    }
    .btn-plain:hover{ border-color:#667eea; color:#667eea; background:#f6f7ff; }
    .btn-mini{
        display:inline-block; padding:5px 14px; border-radius:8px;
        border:1px solid #dfe3ff; background:#f7f8ff; color:#5b63d3; font-size:13px; text-decoration:none;
    }
    .btn-mini:hover{ border-color:#667eea; color:#667eea; background:#eef0ff; }
    .btn-mini-danger:hover{ border-color:#ef4444; color:#ef4444; background:#fff5f5; }

    .status-text{ font-size:13.5px; }
    .st-running{ color:#5b63d3; font-weight:600; }
    .st-wait{ color:#d97706; }
    .st-ended{ color:#9ca3af; }
    .check{ color:#5b63d3; font-weight:700; }

    .field-row{ display:flex; align-items:center; gap:12px; flex-wrap:wrap; }
    .field-row input[type=text]{
        border:1px solid #dfe3ff; border-radius:8px; padding:8px 12px; font-size:14px;
        background:#fff; outline:none; min-width:180px;
    }
    .field-row input[type=text]:focus{ border-color:#667eea; box-shadow:0 0 0 3px rgba(102,126,234,.14); }
    .field-row label{ font-size:14px; color:#4b5575; }
</style>
