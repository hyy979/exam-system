package com.henu.exam.dao;

import com.henu.exam.entity.Submission;
import com.henu.exam.util.DBUtil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SubmissionDao {

    // 查询某场考试的所有提交记录（打包下载时用）
    public List<Submission> listByExamId(Integer examId) throws SQLException {
        String sql = "select id, exam_id as examId, student_id as studentId, file_name as fileName, file_size as fileSize, submit_time as submitTime, ip_address as ipAddress from submission where exam_id = ?";
        List<Map<String, Object>> mapList = DBUtil.queryList(sql, examId);
        List<Submission> list = new ArrayList<>();
        for (Map<String, Object> map : mapList) {
            Submission sub = new Submission();
            sub.setId((Integer) map.get("id"));
            sub.setExamId((Integer) map.get("examId"));
            sub.setStudentId((Integer) map.get("studentId"));
            sub.setFileName((String) map.get("fileName"));
            sub.setFileSize((Long) map.get("fileSize"));
            sub.setSubmitTime((java.util.Date) map.get("submitTime"));
            sub.setIpAddress((String) map.get("ipAddress"));
            list.add(sub);
        }
        return list;
    }

    // 插入或更新提交记录（本次任务虽然不直接做，但先留着备用）
    public int insertOrUpdate(Submission sub) throws SQLException {
        // 数据库设计表里，exam_id 和 student_id 是唯一键，所以如果存在则更新时间
        String sql = "insert into submission (exam_id, student_id, file_name, file_size, ip_address) values (?,?,?,?,?) " +
                "on duplicate key update file_name=?, file_size=?, submit_time=CURRENT_TIMESTAMP, ip_address=?";
        return DBUtil.executeUpdate(sql, sub.getExamId(), sub.getStudentId(), sub.getFileName(), sub.getFileSize(), sub.getIpAddress(),
                sub.getFileName(), sub.getFileSize(), sub.getIpAddress());
    }
}