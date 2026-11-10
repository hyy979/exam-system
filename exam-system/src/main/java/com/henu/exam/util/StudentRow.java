package com.henu.exam.util;

public class StudentRow {
    private String studentNo;
    private String name;
    private String className;

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    @Override
    public String toString() {
        return studentNo + "," + name + "," + className;
    }
}