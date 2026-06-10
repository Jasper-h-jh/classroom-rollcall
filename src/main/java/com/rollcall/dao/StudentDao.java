package com.rollcall.dao;

import com.rollcall.model.Student;
import java.util.List;

/**
 * 学生数据访问接口
 *
 * @version 1.0
 */
public interface StudentDao {

    /**
     * 查询所有学生
     */
    List<Student> findAll();

    /**
     * 根据ID查询学生
     */
    Student findById(int id);

    /**
     * 根据学号查询学生
     */
    Student findByStudentNo(String studentNo);

    /**
     * 添加学生
     */
    int insert(Student student);

    /**
     * 批量添加学生
     */
    int[] batchInsert(List<Student> students);

    /**
     * 更新学生信息
     */
    int update(Student student);

    /**
     * 删除学生
     */
    int deleteById(int id);

    /**
     * 批量删除学生
     */
    int batchDelete(List<Integer> ids);

    /**
     * 根据用户ID查询所有学生
     */
    List<Student> findAllByUserId(int userId);

    /**
     * 根据用户ID和学号查询学生
     */
    Student findByStudentNoAndUserId(String studentNo, int userId);

    /**
     * 根据用户ID统计学生数
     */
    int countByUserId(int userId);

    /**
     * 查询某用户下未曾被点名的学生
     */
    List<Student> findUncalledByUserId(int userId);

    /**
     * 根据用户ID添加学生
     */
    int insertWithUserId(Student student, int userId);

    /**
     * 根据用户ID批量添加学生
     */
    int[] batchInsertWithUserId(List<Student> students, int userId);

    /**
     * 清空所有学生
     */
    int deleteAll();

    /**
     * 更新学生的点名次数（点名+1）
     */
    int incrementCalledCount(int studentId);

    /**
     * 更新学生的回答次数（回答+1）
     */
    int incrementAnsweredCount(int studentId);

    /**
     * 获取学生总数
     */
    int count();

    /**
     * 查询未曾被点名的学生列表
     */
    List<Student> findUncalledStudents();
}
