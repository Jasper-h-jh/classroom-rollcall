package com.rollcall.service;

import com.rollcall.dao.RecordDao;
import com.rollcall.dao.RecordDaoJDBCImpl;
import com.rollcall.dao.StudentDao;
import com.rollcall.dao.StudentDaoJDBCImpl;
import com.rollcall.model.RollCallRecord;
import com.rollcall.model.Student;

import java.util.*;

/**
 * 点名核心业务逻辑 - 加权随机算法
 *
 * 算法说明：
 * 1. 优先从"未曾被点名"的学生中随机选取
 * 2. 若所有学生都被点名过，则按"点名次数少"加权随机选取
 * 3. 被点名学生累计点名次数+1，回答则回答次数+1
 *
 * @version 1.0
 */
public class RollCallService {

    private final StudentDao studentDao = new StudentDaoJDBCImpl();
    private final RecordDao recordDao = new RecordDaoJDBCImpl();

    /**
     * 执行点名：加权随机选择一名学生
     *
     * @return 被选中的学生，若无学生则返回 null
     */
    public Student rollCall(int userId) {
        List<Student> allStudents = studentDao.findAllByUserId(userId);
        if (allStudents.isEmpty()) {
            return null;
        }

        // 策略一：优先从未曾被点名的学生中选择
        List<Student> uncalledStudents = studentDao.findUncalledByUserId(userId);
        if (!uncalledStudents.isEmpty()) {
            // 从未点名列表中随机选择
            int idx = new Random().nextInt(uncalledStudents.size());
            Student selected = uncalledStudents.get(idx);

            // 记录点名
            incrementCall(selected.getId());
            return studentDao.findById(selected.getId());
        }

        // 策略二：所有学生都被点名过，加权随机选择
        // 权重 = 最大点名次数 - 当前点名次数 + 1
        int maxCalled = allStudents.stream()
                .mapToInt(Student::getTotalCalled)
                .max().orElse(1);

        List<Integer> weights = new ArrayList<>();
        int totalWeight = 0;
        for (Student s : allStudents) {
            int weight = maxCalled - s.getTotalCalled() + 1;
            weights.add(weight);
            totalWeight += weight;
        }

        int randomVal = new Random().nextInt(totalWeight);
        int cumulative = 0;
        Student selected = null;
        for (int i = 0; i < allStudents.size(); i++) {
            cumulative += weights.get(i);
            if (randomVal < cumulative) {
                selected = allStudents.get(i);
                break;
            }
        }
        if (selected == null) {
            selected = allStudents.get(0);
        }

        // 记录点名
        incrementCall(selected.getId());
        return studentDao.findById(selected.getId());
    }

    /**
     * 标记学生回答状态
     *
     * @param studentId 学生ID
     * @param answered  是否回答
     */
    public void markAnswer(int studentId, boolean answered) {
        if (answered) {
            studentDao.incrementAnsweredCount(studentId);
        }
        // 记录到点名记录表
        RollCallRecord record = new RollCallRecord(studentId, answered);
        recordDao.insert(record);
    }

    /**
     * 直接点名+记录回答（简化版API）
     *
     * @param studentId 学生ID
     * @param answered  是否回答
     */
    public void recordAnswer(int studentId, boolean answered) {
        studentDao.incrementCalledCount(studentId);
        if (answered) {
            studentDao.incrementAnsweredCount(studentId);
        }
        RollCallRecord record = new RollCallRecord(studentId, answered);
        recordDao.insert(record);
    }

    /**
     * 获取最近的点名记录
     */
    public List<RollCallRecord> getRecentRecords(int limit, int userId) {
        return recordDao.findRecentByUserId(limit, userId);
    }

    /**
     * 获取所有点名记录
     */
    public List<RollCallRecord> getAllRecords(int userId) {
        return recordDao.findAllByUserId(userId);
    }

    /**
     * 增加学生点名次数（仅计数，不记详细记录）
     */
    private void incrementCall(int studentId) {
        studentDao.incrementCalledCount(studentId);
    }
}
