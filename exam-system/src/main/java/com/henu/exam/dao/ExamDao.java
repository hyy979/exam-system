package com.henu.exam.dao;

import com.henu.exam.entity.Exam;
import com.henu.exam.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 考试数据访问层
public class ExamDao {
    // 查询全部考试列表，按创建时间倒序
    public List<Exam> listAll() throws SQLException {
String sql = "select e.*, u.name as creator_name from exam e " +
                "left join user u on e.creator_id = u.id " +
                "order by e.create_time desc";
        List<Exam> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(rowToExam(rs));
            }
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
        return list;
    }

    // 按状态统计考试数量；status 为 null 时统计全部考试
    public int countByStatus(Integer status) throws SQLException {
        String sql = (status == null)
                ? "select count(*) as cnt from exam"
                : "select count(*) as cnt from exam where status = ?";
        Map<String, Object> row = (status == null)
                ? DBUtil.queryOne(sql)
                : DBUtil.queryOne(sql, status);
        if (row == null || row.get("cnt") == null) {
            return 0;
        }
        return ((Number) row.get("cnt")).intValue();
    }

    // 根据状态查询考试列表
    public List<Exam> listByStatus(Integer status) throws SQLException {
        String sql = "select e.*, u.name as creator_name from exam e left join user u on e.creator_id = u.id where e.status = ? order by e.create_time desc";
        List<Exam> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, status);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(rowToExam(rs));
            }
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
        return list;
    }

    // 根据ID查询单条考试
    public Exam getById(Integer id) throws SQLException {
        String sql = "select e.*, u.name as creator_name from exam e left join user u on e.creator_id = u.id where e.id = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rowToExam(rs);
            }
            return null;
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
    }

    // 查询当前进行中的考试（最多1场）
    public Exam getCurrentRunning() throws SQLException {
        String sql = "select * from exam where status = 1 limit 1";
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rowToExam(rs);
            }
            return null;
        } finally {
            DBUtil.close(rs, pstmt, conn);
        }
    }

    // 新增考试，返回生成的考试ID
    public int insert(Exam exam) throws SQLException {
        String sql = "insert into exam (name, start_time, auto_start, duration, status, creator_id, description, create_time) values (?,?,?,?,?,?,?,?)";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, exam.getName());
            pstmt.setObject(2, exam.getStartTime());
            pstmt.setInt(3, exam.getAutoStart());
            pstmt.setObject(4, exam.getDuration());
            pstmt.setInt(5, 0); // 初始状态：未开始
            pstmt.setInt(6, exam.getCreatorId());
            pstmt.setString(7, exam.getDescription());
            pstmt.setObject(8, LocalDateTime.now());
            pstmt.executeUpdate();

            // 获取自增主键
            ResultSet keys = pstmt.getGeneratedKeys();
            if (keys.next()) {
                return keys.getInt(1);
            }
            return 0;
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 修改考试基本信息（仅未开始状态可修改）
    public int updateBasicInfo(Exam exam) throws SQLException {
        String sql = "update exam set name=?, start_time=?, auto_start=?, duration=?, description=? where id=? and status=0";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, exam.getName());
            pstmt.setObject(2, exam.getStartTime());
            pstmt.setInt(3, exam.getAutoStart());
            pstmt.setObject(4, exam.getDuration());
            pstmt.setString(5, exam.getDescription());
            pstmt.setInt(6, exam.getId());
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 开启考试：更新状态+记录实际开始时间
    public int startExam(Integer id) throws SQLException {
        String sql = "update exam set status=1, actual_start_time=? where id=?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setObject(1, LocalDateTime.now());
            pstmt.setInt(2, id);
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 更新试卷下载状态（P0-4 阻断项要求）
    public int updatePaperDownloaded(Integer id) throws SQLException {
        String sql = "update exam set paper_downloaded = 1 where id = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }
    // 结束考试：更新状态+记录实际结束时间
    public int endExam(Integer id) throws SQLException {
        String sql = "update exam set status=2, actual_end_time=? where id=?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setObject(1, LocalDateTime.now());
            pstmt.setInt(2, id);
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 更新试卷文件名
    public int updatePaperFile(Integer id, String fileName) throws SQLException {
        String sql = "update exam set paper_file = ? where id = ?";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, fileName);
            pstmt.setInt(2, id);
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 删除考试（仅未开始状态可删除）
    public int deleteById(Integer id) throws SQLException {
        String sql = "delete from exam where id = ? and status in (0, 3)";
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            return pstmt.executeUpdate();
        } finally {
            DBUtil.close(pstmt, conn);
        }
    }

    // 内部工具：ResultSet行转为Exam对象
    private Exam rowToExam(ResultSet rs) throws SQLException {
        Exam exam = new Exam();
        exam.setId(rs.getInt("id"));
        exam.setName(rs.getString("name"));
        exam.setStartTime(rs.getObject("start_time", LocalDateTime.class));
        exam.setAutoStart(rs.getInt("auto_start"));
        exam.setDuration(rs.getObject("duration", Integer.class));
        exam.setStatus(rs.getInt("status"));
        exam.setCreatorId(rs.getInt("creator_id"));
        exam.setPaperFile(rs.getString("paper_file"));
        exam.setDescription(rs.getString("description"));
        exam.setCreateTime(rs.getObject("create_time", LocalDateTime.class));
        exam.setActualStartTime(rs.getObject("actual_start_time", LocalDateTime.class));
        exam.setActualEndTime(rs.getObject("actual_end_time", LocalDateTime.class));
        exam.setPaperDownloaded(rs.getInt("paper_downloaded"));
// creator_name 只有 listAll 的联表查询才有，其它查询读不到就跳过
        try {
            exam.setCreatorName(rs.getString("creator_name"));
        } catch (SQLException ignore) {
        }
        return exam;
    }

    // 【#40】考试清理：状态置为 3（已清理）
    public int markCleaned(Integer id) throws SQLException {
        String sql = "update exam set status = 3 where id = ?";
        return DBUtil.executeUpdate(sql, id);
    }

    // 统计某教师创建的考试数量（用于删除教师二次确认）
    public int countByCreatorId(Integer creatorId) throws SQLException {
        String sql = "select count(*) as cnt from exam where creator_id = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, creatorId);
        if (map == null) return 0;
        Object v = map.get("cnt");
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

}