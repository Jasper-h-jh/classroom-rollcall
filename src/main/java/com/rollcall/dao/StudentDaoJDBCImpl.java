package com.rollcall.dao;

import com.rollcall.model.Student;
import com.rollcall.util.JDBCUtil;

import java.sql.*;
import java.util.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生数据访问层 JDBC 实现
 * 参考课程资料 StudentDaoJDBCImpl 模式
 *
 * @version 1.0
 */
public class StudentDaoJDBCImpl implements StudentDao {

    @Override
    public List<Student> findAll() {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student ORDER BY student_no";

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
    public Student findById(int id) {
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return null;
    }

    @Override
    public Student findByStudentNo(String studentNo) {
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE student_no = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, studentNo);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return null;
    }

    @Override
    public int insert(Student student) {
        String sql = "INSERT INTO student (student_no, name, class_name) VALUES (?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, student.getStudentNo());
            pstmt.setString(2, student.getName());
            pstmt.setString(3, student.getClassName());
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int[] batchInsert(List<Student> students) {
        String sql = "INSERT INTO student (student_no, name, class_name) VALUES (?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            conn.setAutoCommit(false);
            pstmt = conn.prepareStatement(sql);
            for (Student s : students) {
                pstmt.setString(1, s.getStudentNo());
                pstmt.setString(2, s.getName());
                pstmt.setString(3, s.getClassName());
                pstmt.addBatch();
            }
            int[] results = pstmt.executeBatch();
            conn.commit();
            return results;
        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            return new int[0];
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int update(Student student) {
        String sql = "UPDATE student SET student_no=?, name=?, class_name=? WHERE id=?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, student.getStudentNo());
            pstmt.setString(2, student.getName());
            pstmt.setString(3, student.getClassName());
            pstmt.setInt(4, student.getId());
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int deleteById(int id) {
        String sql = "DELETE FROM student WHERE id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, id);
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int batchDelete(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) return 0;

        StringBuilder sql = new StringBuilder("DELETE FROM student WHERE id IN (");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) sql.append(", ");
            sql.append("?");
        }
        sql.append(")");

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql.toString());
            for (int i = 0; i < ids.size(); i++) {
                pstmt.setInt(i + 1, ids.get(i));
            }
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int deleteAll() {
        String sql = "DELETE FROM student";

        Connection conn = null;
        Statement stmt = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            return stmt.executeUpdate(sql);
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, stmt);
        }
    }

    @Override
    public int incrementCalledCount(int studentId) {
        String sql = "UPDATE student SET total_called = total_called + 1 WHERE id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, studentId);
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int incrementAnsweredCount(int studentId) {
        String sql = "UPDATE student SET total_answered = total_answered + 1 WHERE id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, studentId);
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int count() {
        String sql = "SELECT COUNT(*) FROM student";

        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, stmt, rs);
        }
        return 0;
    }

    @Override
    public List<Student> findUncalledStudents() {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE total_called = 0 " +
                     "ORDER BY student_no";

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
    public List<Student> findAllByUserId(int userId) {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE user_id = ? ORDER BY student_no";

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
    public Student findByStudentNoAndUserId(String studentNo, int userId) {
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE student_no = ? AND user_id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, studentNo);
            pstmt.setInt(2, userId);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            JDBCUtil.close(conn, pstmt, rs);
        }
        return null;
    }

    @Override
    public int countByUserId(int userId) {
        String sql = "SELECT COUNT(*) FROM student WHERE user_id = ?";

        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setInt(1, userId);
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
    public List<Student> findUncalledByUserId(int userId) {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT id, student_no, name, class_name, " +
                     "total_called, total_answered, created_at " +
                     "FROM student WHERE total_called = 0 AND user_id = ? " +
                     "ORDER BY student_no";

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
    public int insertWithUserId(Student student, int userId) {
        String sql = "INSERT INTO student (student_no, name, class_name, user_id) VALUES (?, ?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, student.getStudentNo());
            pstmt.setString(2, student.getName());
            pstmt.setString(3, student.getClassName());
            pstmt.setInt(4, userId);
            return pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    @Override
    public int[] batchInsertWithUserId(List<Student> students, int userId) {
        String sql = "INSERT INTO student (student_no, name, class_name, user_id) VALUES (?, ?, ?, ?)";

        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = JDBCUtil.getConnection();
            conn.setAutoCommit(false);
            pstmt = conn.prepareStatement(sql);
            for (Student s : students) {
                pstmt.setString(1, s.getStudentNo());
                pstmt.setString(2, s.getName());
                pstmt.setString(3, s.getClassName());
                pstmt.setInt(4, userId);
                pstmt.addBatch();
            }
            int[] results = pstmt.executeBatch();
            conn.commit();
            return results;
        } catch (SQLException e) {
            // 批量插入失败（通常因为唯一约束冲突），回退为逐条插入
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) {}
            JDBCUtil.close(conn, pstmt);

            // 逐条插入，跳过失败的记录
            int[] results = new int[students.size()];
            for (int i = 0; i < students.size(); i++) {
                Student s = students.get(i);
                Connection c2 = null;
                PreparedStatement ps2 = null;
                try {
                    c2 = JDBCUtil.getConnection();
                    ps2 = c2.prepareStatement(sql);
                    ps2.setString(1, s.getStudentNo());
                    ps2.setString(2, s.getName());
                    ps2.setString(3, s.getClassName());
                    ps2.setInt(4, userId);
                    results[i] = ps2.executeUpdate();
                } catch (SQLException ex) {
                    results[i] = 0; // 该条因约束冲突跳过
                } finally {
                    JDBCUtil.close(c2, ps2);
                }
            }
            return results;
        } finally {
            JDBCUtil.close(conn, pstmt);
        }
    }

    /**
     * 将 ResultSet 一行映射为 Student 对象
     */

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        s.setStudentNo(rs.getString("student_no"));
        s.setName(rs.getString("name"));
        s.setClassName(rs.getString("class_name"));
        s.setTotalCalled(rs.getInt("total_called"));
        s.setTotalAnswered(rs.getInt("total_answered"));
        s.setCreatedAt(rs.getString("created_at"));
        return s;
    }
}
