package com.henu.exam.dao;

import com.henu.exam.entity.Student;
import com.henu.exam.util.DBUtil;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StudentDao {

    // 批量插入学生（用于 Excel 导入）
    public void batchInsert(List<Student> students, Integer examId) throws SQLException {
        String sql = "insert into student (exam_id, student_no, name, class_name) values (?,?,?,?)";
        List<Object[]> paramsList = new ArrayList<>();
        for (Student s : students) {
            paramsList.add(new Object[]{examId, s.getStudentNo(), s.getName(), s.getClassName()});
        }
        // 假设 DBUtil 里有批量执行的方法（如果没有，后面教你补）
        DBUtil.executeBatch(sql, paramsList);
    }

    // 单条插入
    public int insert(Student s) throws SQLException {
        String sql = "insert into student (exam_id, student_no, name, class_name) values (?,?,?,?)";
        return DBUtil.executeUpdate(sql, s.getExamId(), s.getStudentNo(), s.getName(), s.getClassName());
    }

    // 校验学号是否已存在（防止重复导入）
    public Student findByExamIdAndNo(Integer examId, String studentNo) throws SQLException {
        String sql = "select id, exam_id as examId, student_no as studentNo, name, class_name as className from student where exam_id = ? and student_no = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, examId, studentNo);
        if (map == null) return null;
        return mapToStudent(map);
    }

    // 根据主键ID查询学生
    public Student findById(Integer id) throws SQLException {
        String sql = "select id, exam_id as examId, student_no as studentNo, name, class_name as className from student where id = ?";
        Map<String, Object> map = DBUtil.queryOne(sql, id);
        if (map == null) return null;
        return mapToStudent(map);
    }

    // 查询某场考试的所有学生
    public List<Student> listByExamId(Integer examId) throws SQLException {
        String sql = "select id, exam_id as examId, student_no as studentNo, name, class_name as className from student where exam_id = ?";
        // 假设 DBUtil 有 queryList 返回 List<Map>
        List<Map<String, Object>> mapList = DBUtil.queryList(sql, examId);
        List<Student> list = new ArrayList<>();
        for (Map<String, Object> map : mapList) {
            list.add(mapToStudent(map));
        }
        return list;
    }

    // 删除单个学生
    public int deleteById(Integer id) throws SQLException {
        String sql = "delete from student where id = ?";
        return DBUtil.executeUpdate(sql, id);
    }

    // 私有方法：Map 转实体类（模仿组长的写法）
    private Student mapToStudent(Map<String, Object> map) {
        Student s = new Student();
        s.setId((Integer) map.get("id"));
        s.setExamId((Integer) map.get("examId"));
        s.setStudentNo((String) map.get("studentNo"));
        s.setName((String) map.get("name"));
        s.setClassName((String) map.get("className"));
        return s;
    }
    // 修改学生姓名、班级（学号不允许改）
    public int update(Student s) throws SQLException {
        String sql = "update student set name = ?, class_name = ? where id = ?";
        return DBUtil.executeUpdate(sql, s.getName(), s.getClassName(), s.getId());
    }

    // 按学号跨考试查询（学生登录身份核验用，同一学号在多个名单里取任意一条）
    public Student findByStudentNo(String studentNo) throws SQLException {
        String sql = "select id, exam_id as examId, student_no as studentNo, name, class_name as className "
                + "from student where student_no = ? order by id limit 1";
        Map<String, Object> map = DBUtil.queryOne(sql, studentNo);
        if (map == null) return null;
        return mapToStudent(map);
    }

    // 【#47】学生端：按学号查本人所在名单对应的考试（已清理 status=3 不返回）
    public List<Map<String, Object>> listMyExams(String studentNo) throws SQLException {
        String sql = "select e.id as id, e.name as name, e.start_time as startTime, "
                + "e.duration as duration, e.status as status, e.actual_start_time as actualStartTime "
                + "from student s "
                + "join exam e on e.id = s.exam_id "
                + "where s.student_no = ? and e.status in (0, 1, 2) "
                + "order by e.start_time desc";
        return DBUtil.queryList(sql, studentNo);
    }

    // 【#40】按考试删除全部名单记录
    public int deleteByExamId(Integer examId) throws SQLException {
        String sql = "delete from student where exam_id = ?";
        return DBUtil.executeUpdate(sql, examId);
    }

}