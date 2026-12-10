package com.henu.exam.entity;

import java.math.BigDecimal;
import java.util.Date;

public class Submission {
    private Integer id;
    private Integer examId;
    private Integer studentId;
    private String fileName;
    private Long fileSize;
    private Date submitTime;
    private String ipAddress;
    // 成绩，null 表示未批改（#54）
    private BigDecimal score;

    // 生成 Getter 和 Setter (Alt + Insert 快捷键)
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getExamId() { return examId; }
    public void setExamId(Integer examId) { this.examId = examId; }
    public Integer getStudentId() { return studentId; }
    public void setStudentId(Integer studentId) { this.studentId = studentId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
}
