package com.henu.exam.entity;

import java.time.LocalDateTime;

// 考试实体类，对应数据库 exam 表
public class Exam {
    private Integer id;
    private String name;
    private LocalDateTime startTime;
    private Integer autoStart; // 0-否 1-是
    private Integer duration; // 考试时长，单位分钟
    private Integer status; // 0-未开始 1-进行中 2-已结束 3-已清理
    private Integer creatorId;
    private String creatorName; // 创建者姓名（联表带出，非表字段，#84）
    private String paperFile; // 试卷文件名
    private String description;
    private LocalDateTime createTime;
    private LocalDateTime actualStartTime;
    private LocalDateTime actualEndTime;
    private Integer paperDownloaded; // 0-未下载 1-已下载

    // 无参构造
    public Exam() {}

    // Getter & Setter
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public Integer getAutoStart() { return autoStart; }
    public void setAutoStart(Integer autoStart) { this.autoStart = autoStart; }

    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getCreatorId() { return creatorId; }
    public void setCreatorId(Integer creatorId) { this.creatorId = creatorId; }

    public String getCreatorName() { return creatorName; }
    public void setCreatorName(String creatorName) { this.creatorName = creatorName; }

    public String getPaperFile() { return paperFile; }
    public void setPaperFile(String paperFile) { this.paperFile = paperFile; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public LocalDateTime getActualStartTime() { return actualStartTime; }
    public void setActualStartTime(LocalDateTime actualStartTime) { this.actualStartTime = actualStartTime; }

    public LocalDateTime getActualEndTime() { return actualEndTime; }
    public void setActualEndTime(LocalDateTime actualEndTime) { this.actualEndTime = actualEndTime; }

    public Integer getPaperDownloaded() { return paperDownloaded; }
    public void setPaperDownloaded(Integer paperDownloaded) { this.paperDownloaded = paperDownloaded; }
}