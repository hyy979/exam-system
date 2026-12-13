package com.henu.exam.dao;

import com.henu.exam.entity.Submission;
import com.henu.exam.util.DBUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SubmissionDao {

    // 查询某场考试的所有提交记录（打包下载时用）
    public List<Submission> listByExamId(Integer examId) throws SQLException {
        String sql = "select id, exam_id as examId, student_id as studentId, file_name as fileName, " +
                "file_size as fileSize, submit_time as submitTime, ip_address as ipAddress, score as score " +
                "from submission where exam_id = ?";
        List<Map<String, Object>> mapList = DBUtil.queryList(sql, examId);
        List<Submission> list = new ArrayList<>();
        for (Map<String, Object> map : mapList) {
            Submission sub = new Submission();
            sub.setId((Integer) map.get("id"));
            sub.setExamId((Integer) map.get("examId"));
            sub.setStudentId((Integer) map.get("studentId"));
            sub.setFileName((String) map.get("fileName"));
            Object fileSize = map.get("fileSize");
            sub.setFileSize(fileSize instanceof Number ? ((Number) fileSize).longValue() : null);
            // Connector/J 8 对 DATETIME 返回 LocalDateTime，不能直接强转成 Date
            Object submitTime = map.get("submitTime");
            if (submitTime instanceof java.time.LocalDateTime) {
                sub.setSubmitTime(java.sql.Timestamp.valueOf((java.time.LocalDateTime) submitTime));
            } else if (submitTime instanceof java.util.Date) {
                sub.setSubmitTime((java.util.Date) submitTime);
            }
            sub.setIpAddress((String) map.get("ipAddress"));
            Object score = map.get("score");
            sub.setScore(score == null ? null : new BigDecimal(score.toString()));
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

    // 录入成绩：只更新已存在的提交记录，返回影响行数（0 表示该学生本场没有提交）
    public int updateScore(Integer examId, Integer studentId, BigDecimal score) throws SQLException {
        String sql = "update submission set score = ? where exam_id = ? and student_id = ?";
        return DBUtil.executeUpdate(sql, score, examId, studentId);
    }

    // 教师端：某场考试的学生成绩列表（student 左连 submission，没交卷的学生也要列出来）
    public List<Map<String, Object>> listScoresByExam(Integer examId) throws SQLException {
        String sql = "select s.id as studentId, s.student_no as studentNo, s.name as studentName, " +
                "s.class_name as className, sub.id as submissionId, sub.file_name as fileName, " +
                "sub.submit_time as submitTime, sub.score as score " +
                "from student s " +
                "left join submission sub on sub.exam_id = s.exam_id and sub.student_id = s.id " +
                "where s.exam_id = ? " +
                "order by s.student_no";
        return DBUtil.queryList(sql, examId);
    }

    // 学生端：按学号查本人所有已结束考试的成绩（学号可能出现在多场考试的名单里）
    public List<Map<String, Object>> listScoresByStudentNo(String studentNo) throws SQLException {
        String sql = "select e.id as examId, e.name as examName, e.status as examStatus, " +
                "e.start_time as startTime, e.actual_end_time as actualEndTime, " +
                "sub.submit_time as submitTime, sub.file_name as fileName, sub.score as score " +
                "from student s " +
                "join exam e on e.id = s.exam_id " +
                "left join submission sub on sub.exam_id = s.exam_id and sub.student_id = s.id " +
                "where s.student_no = ? and e.status >= 2 " +
                "order by e.start_time desc";
        return DBUtil.queryList(sql, studentNo);
    }

    // 【#47】学生端：本人在某场考试的提交记录
    public List<Map<String, Object>> listByExamAndStudentNo(Integer examId, String studentNo) throws SQLException {
        String sql = "select sub.id as id, sub.file_name as fileName, "
                + "sub.file_size as fileSize, sub.submit_time as submitTime "
                + "from submission sub "
                + "join student s on s.id = sub.student_id "
                + "where sub.exam_id = ? and s.student_no = ? "
                + "order by sub.submit_time desc";
        return DBUtil.queryList(sql, examId, studentNo);
    }

    // 【#47】学生端下载本人答卷：按 examId + 学号取单条提交记录
    public Submission findByExamAndStudentNo(Integer examId, String studentNo) throws SQLException {
        String sql = "select sub.id, sub.exam_id as examId, sub.student_id as studentId, "
                + "sub.file_name as fileName, sub.file_size as fileSize, "
                + "sub.submit_time as submitTime, sub.ip_address as ipAddress, sub.score as score "
                + "from submission sub "
                + "join student s on s.id = sub.student_id "
                + "where sub.exam_id = ? and s.student_no = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, examId, studentNo);
        return map == null ? null : mapToSubmission(map);
    }

    // 【#47】Map 转 Submission，时间字段兼容 Connector/J 8 的 LocalDateTime
    private Submission mapToSubmission(Map<String, Object> map) {
        Submission sub = new Submission();
        sub.setId((Integer) map.get("id"));
        sub.setExamId((Integer) map.get("examId"));
        sub.setStudentId((Integer) map.get("studentId"));
        sub.setFileName((String) map.get("fileName"));
        Object fileSize = map.get("fileSize");
        sub.setFileSize(fileSize instanceof Number ? ((Number) fileSize).longValue() : null);
        Object submitTime = map.get("submitTime");
        if (submitTime instanceof java.time.LocalDateTime) {
            sub.setSubmitTime(java.sql.Timestamp.valueOf((java.time.LocalDateTime) submitTime));
        } else if (submitTime instanceof java.util.Date) {
            sub.setSubmitTime((java.util.Date) submitTime);
        }
        sub.setIpAddress((String) map.get("ipAddress"));
        Object score = map.get("score");
        sub.setScore(score == null ? null : new BigDecimal(score.toString()));
        return sub;
    }

    // 【#40】按考试删除全部提交记录（清理考试时用）
    public int deleteByExamId(Integer examId) throws SQLException {
        String sql = "delete from submission where exam_id = ?";
        return DBUtil.executeUpdate(sql, examId);
    }

}
