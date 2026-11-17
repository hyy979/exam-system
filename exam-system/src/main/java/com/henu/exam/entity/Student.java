package com.henu.exam.entity;

import java.util.Date;

public class Student {
    private Integer id;
    private Integer examId;
    private String studentNo;
    private String name;
    private String className;
    private Date createTime;

    // 生成 Getter 和 Setter (Alt + Insert 快捷键)
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getExamId() { return examId; }
    public void setExamId(Integer examId) { this.examId = examId; }
    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}