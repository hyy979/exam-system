package com.henu.exam.dao;

import com.henu.exam.entity.Notice;
import com.henu.exam.util.DBUtil;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class NoticeDao {

    // 发布通知，创建时间由数据库默认 CURRENT_TIMESTAMP 生成
    public int insert(Integer examId, Integer teacherId, String content) throws SQLException {
        String sql = "insert into notice (exam_id, teacher_id, content) values (?,?,?)";
        return DBUtil.executeUpdate(sql, examId, teacherId, content);
    }

    // 按主键查通知
    public Notice getById(Integer id) throws SQLException {
        String sql = "select id, exam_id as examId, teacher_id as teacherId, content, create_time as createTime " +
                "from notice where id = ?";
        return mapToNotice(DBUtil.queryOne(sql, id));
    }

    // 按主键删除
    public int deleteById(Integer id) throws SQLException {
        String sql = "delete from notice where id = ?";
        return DBUtil.executeUpdate(sql, id);
    }

    // 按考试ID批量删除通知（考试清理时使用）
    public int deleteByExamId(Integer examId) throws SQLException {
        String sql = "delete from notice where exam_id = ?";
        return DBUtil.executeUpdate(sql, examId);
    }

    // 查询某场考试未过期的通知，按 create_time 倒序；teacherName 取 user.name
    public List<Notice> listValidByExamId(Integer examId, int keepMinutes) throws SQLException {
        String sql = "select n.id, n.exam_id as examId, n.teacher_id as teacherId, n.content, " +
                "n.create_time as createTime, u.name as teacherName " +
                "from notice n left join user u on n.teacher_id = u.id " +
                "where n.exam_id = ? " +
                "and n.create_time > DATE_SUB(NOW(), INTERVAL ? MINUTE) " +
                "order by n.create_time desc";

        List<Map<String, Object>> maps = DBUtil.queryList(sql, examId, keepMinutes);
        List<Notice> list = new ArrayList<>();
        for (Map<String, Object> map : maps) {
            list.add(mapToNotice(map));
        }
        return list;
    }

    private Notice mapToNotice(Map<String, Object> map) {
        if (map == null) return null;
        Notice n = new Notice();
        n.setId(toInteger(map.get("id")));
        n.setExamId(toInteger(map.get("examId")));
        n.setTeacherId(toInteger(map.get("teacherId")));
        n.setContent((String) map.get("content"));
        n.setCreateTime(toLocalDateTime(map.get("createTime")));
        Object teacherName = map.get("teacherName");
        n.setTeacherName(teacherName == null ? "" : teacherName.toString());
        return n;
    }

    private Integer toInteger(Object v) {
        return v instanceof Number ? ((Number) v).intValue() : null;
    }

    private LocalDateTime toLocalDateTime(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime) return (LocalDateTime) v;
        if (v instanceof Timestamp) return ((Timestamp) v).toLocalDateTime();
        return null;
    }
}