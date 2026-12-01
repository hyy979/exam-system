package com.henu.exam.entity;

import java.time.LocalDateTime;

// 用户实体类，对应数据库user表
public class User {
    private Integer id;
    private String username;
    private String password;
    private String name;
    private Integer role; // 1-管理员 2-教师 （学生不入本表，会话中临时 role=3）
    private Integer isAdmin; // 0-否 1-超级管理员
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 无参构造
    public User() {}

    // Getter & Setter
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getRole() { return role; }
    public void setRole(Integer role) { this.role = role; }

    public Integer getIsAdmin() { return isAdmin; }
    public void setIsAdmin(Integer isAdmin) { this.isAdmin = isAdmin; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}