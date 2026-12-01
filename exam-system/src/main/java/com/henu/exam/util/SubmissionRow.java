package com.henu.exam.util;

public class SubmissionRow {
    private String className;
    private String studentNo;
    private String name;
    private boolean isLogged;
    private String ip;
    private boolean isSubmitted;
    private String lastSubmitTime;
    private String fileName;

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isLogged() { return isLogged; }
    public void setLogged(boolean logged) { isLogged = logged; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }

    public boolean isSubmitted() { return isSubmitted; }
    public void setSubmitted(boolean submitted) { isSubmitted = submitted; }

    public String getLastSubmitTime() { return lastSubmitTime; }
    public void setLastSubmitTime(String lastSubmitTime) { this.lastSubmitTime = lastSubmitTime; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
}