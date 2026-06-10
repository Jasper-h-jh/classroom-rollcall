package com.rollcall.dao;

import com.rollcall.model.RollCallRecord;
import java.util.List;
import java.util.Map;

/**
 * 点名记录数据访问接口
 *
 * @version 1.0
 */
public interface RecordDao {

    /**
     * 添加一条点名记录
     */
    int insert(RollCallRecord record);

    /**
     * 根据学生ID查询其所有点名记录
     */
    List<RollCallRecord> findByStudentId(int studentId);

    /**
     * 查询所有点名记录（按时间倒序）
     */
    List<RollCallRecord> findAll();

    /**
     * 查询最近N条点名记录（用于首页展示）
     */
    List<RollCallRecord> findRecent(int limit);

    /**
     * 统计某个学生的点名次数
     */
    int countByStudentId(int studentId);

    /**
     * 统计某个学生回答次数
     */
    int countAnsweredByStudentId(int studentId);

    /**
     * 根据用户ID查询所有点名记录
     */
    List<RollCallRecord> findAllByUserId(int userId);

    /**
     * 根据用户ID查询最近N条记录
     */
    List<RollCallRecord> findRecentByUserId(int limit, int userId);

    /**
     * 根据用户ID获取班级统计
     */
    List<Map<String, Object>> getStatisticsByUserId(int userId);

    /**
     * 班级统计：每个学生的点名次数、回答次数、回答率
     */
    List<Map<String, Object>> getStatistics();
}
