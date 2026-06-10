package com.rollcall.dao;

import com.rollcall.model.RollCallRecord;
import com.rollcall.util.JDBCUtil;

import java.sql.*;
import java.util.*;

/**
 * 点名记录数据访问层 JDBC 实现
 *
 * @version 1.0
 */
public class RecordDaoJDBCImpl implements RecordDao {

    @Override
    public int insert(RollCallRecord record) {
        String sql = "INSERT INTO roll_call_record (student_id, answered, note) " +
                     "VALUES (?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, record.getStudentId());
            pstmt.setInt(2, record.isAnswered() ? 1 : 0);
            pstmt.setString(3, record.getNote());
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public List<RollCallRecord> findByStudentId(int studentId) {
        List<RollCallRecord> list = new ArrayList<>();
        String sql = "SELECT r.id, r.student_id, r.called_time, r.answered, r.note, " +
                     "s.name AS student_name, s.student_no " +
                     "FROM roll_call_record r " +
                     "JOIN student s ON r.student_id = s.id " +
                     "WHERE r.student_id = ? " +
                     "ORDER BY r.called_time DESC";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, studentId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    @Override
    public List<RollCallRecord> findAll() {
        List<RollCallRecord> list = new ArrayList<>();
        String sql = "SELECT r.id, r.student_id, r.called_time, r.answered, r.note, " +
                     "s.name AS student_name, s.student_no " +
                     "FROM roll_call_record r " +
                     "JOIN student s ON r.student_id = s.id " +
                     "ORDER BY r.called_time DESC";

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, stmt, rs);
        }
        return list;
    }

    @Override
    public List<RollCallRecord> findRecent(int limit) {
        List<RollCallRecord> list = new ArrayList<>();
        String sql = "SELECT TOP " + limit +
                     " r.id, r.student_id, r.called_time, r.answered, r.note, " +
                     "s.name AS student_name, s.student_no " +
                     "FROM roll_call_record r " +
                     "JOIN student s ON r.student_id = s.id " +
                     "ORDER BY r.called_time DESC";

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, stmt, rs);
        }
        return list;
    }

    @Override
    public int countByStudentId(int studentId) {
        String sql = "SELECT COUNT(*) FROM roll_call_record WHERE student_id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, studentId);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return 0;
    }

    @Override
    public int countAnsweredByStudentId(int studentId) {
        String sql = "SELECT COUNT(*) FROM roll_call_record " +
                     "WHERE student_id = ? AND answered = 1";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, studentId);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return 0;
    }


    @Override
    public List<RollCallRecord> findAllByUserId(int userId) {
        List<RollCallRecord> list = new ArrayList<>();
        String sql = "SELECT r.id, r.student_id, r.called_time, r.answered, r.note, " +
                     "s.name AS student_name, s.student_no " +
                     "FROM roll_call_record r " +
                     "JOIN student s ON r.student_id = s.id " +
                     "WHERE r.user_id = ? " +
                     "ORDER BY r.called_time DESC";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    @Override
    public List<RollCallRecord> findRecentByUserId(int limit, int userId) {
        List<RollCallRecord> list = new ArrayList<>();
        String sql = "SELECT TOP " + limit +
                     " r.id, r.student_id, r.called_time, r.answered, r.note, " +
                     "s.name AS student_name, s.student_no " +
                     "FROM roll_call_record r " +
                     "JOIN student s ON r.student_id = s.id " +
                     "WHERE r.user_id = ? " +
                     "ORDER BY r.called_time DESC";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getStatisticsByUserId(int userId) {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT s.id, s.student_no, s.name, s.class_name, " +
                     "s.total_called, s.total_answered, " +
                     "CASE WHEN s.total_called = 0 THEN 0 " +
                     "ELSE CAST(s.total_answered AS FLOAT) / s.total_called END AS answer_rate " +
                     "FROM student s WHERE s.user_id = ? ORDER BY answer_rate DESC";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", rs.getInt("id"));
                map.put("studentNo", rs.getString("student_no"));
                map.put("name", rs.getString("name"));
                map.put("className", rs.getString("class_name"));
                map.put("totalCalled", rs.getInt("total_called"));
                map.put("totalAnswered", rs.getInt("total_answered"));
                map.put("answerRate", rs.getDouble("answer_rate"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getStatistics() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT s.id, s.student_no, s.name, s.class_name, " +
                     "s.total_called, s.total_answered, " +
                     "CASE WHEN s.total_called = 0 THEN 0 " +
                     "ELSE CAST(s.total_answered AS FLOAT) / s.total_called END AS answer_rate " +
                     "FROM student s ORDER BY answer_rate DESC";

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            while (rs.next()) {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("id", rs.getInt("id"));
                map.put("studentNo", rs.getString("student_no"));
                map.put("name", rs.getString("name"));
                map.put("className", rs.getString("class_name"));
                map.put("totalCalled", rs.getInt("total_called"));
                map.put("totalAnswered", rs.getInt("total_answered"));
                map.put("answerRate", rs.getDouble("answer_rate"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, stmt, rs);
        }
        return list;
    }

    /**
     * 将 ResultSet 一行映射为 RollCallRecord 对象
     */
    private RollCallRecord mapRow(ResultSet rs) throws SQLException {
        RollCallRecord r = new RollCallRecord();
        r.setId(rs.getInt("id"));
        r.setStudentId(rs.getInt("student_id"));
        r.setCalledTime(rs.getString("called_time"));
        r.setAnswered(rs.getInt("answered") == 1);
        r.setNote(rs.getString("note"));
        // 关联字段（可能为 null）
        try {
            r.setStudentName(rs.getString("student_name"));
            r.setStudentNo(rs.getString("student_no"));
        } catch (SQLException ignored) {
            // 无 JOIN 查询时跳过
        }
        return r;
    }
}
