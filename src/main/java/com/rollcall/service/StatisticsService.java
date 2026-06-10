package com.rollcall.service;

import com.rollcall.dao.RecordDao;
import com.rollcall.dao.RecordDaoJDBCImpl;
import com.rollcall.dao.StudentDao;
import com.rollcall.dao.StudentDaoJDBCImpl;
import com.rollcall.model.Student;

import java.util.*;

/**
 * 统计服务 - 提供班级/个人统计、排名等功能
 *
 * @version 1.0
 */
public class StatisticsService {

    private final StudentDao studentDao = new StudentDaoJDBCImpl();
    private final RecordDao recordDao = new RecordDaoJDBCImpl();

    /**
     * 获取全班统计概况
     */
    public Map<String, Object> getOverview(int userId) {
        Map<String, Object> overview = new LinkedHashMap<>();
        List<Student> students = studentDao.findAllByUserId(userId);

        overview.put("totalStudents", students.size());

        int totalCalls = students.stream().mapToInt(Student::getTotalCalled).sum();
        int totalAnswers = students.stream().mapToInt(Student::getTotalAnswered).sum();
        overview.put("totalCalls", totalCalls);
        overview.put("totalAnswers", totalAnswers);

        double avgRate = students.isEmpty() ? 0 :
                students.stream().mapToDouble(Student::getAnswerRate).average().orElse(0);
        overview.put("averageAnswerRate", String.format("%.1f%%", avgRate * 100));

        int neverCalled = (int) students.stream()
                .filter(s -> s.getTotalCalled() == 0).count();
        overview.put("neverCalledCount", neverCalled);

        return overview;
    }

    /**
     * 获取学生排名（按回答率从高到低）
     */
    public List<Map<String, Object>> getRanking(int userId) {
        return recordDao.getStatisticsByUserId(userId);
    }

    /**
     * 获取个人详细统计
     */
    public Map<String, Object> getStudentStats(int studentId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        Student s = studentDao.findById(studentId);
        if (s == null) return stats;

        stats.put("student", s);
        stats.put("totalCalled", s.getTotalCalled());
        stats.put("totalAnswered", s.getTotalAnswered());
        stats.put("answerRate", String.format("%.1f%%", s.getAnswerRate() * 100));
        stats.put("records", recordDao.findByStudentId(studentId));

        return stats;
    }

    /**
     * 获取用于图表展示的数据
     */
    public Map<String, Object> getChartData(int userId) {
        Map<String, Object> chartData = new LinkedHashMap<>();
        List<Map<String, Object>> ranking = recordDao.getStatisticsByUserId(userId);

        // 回答率分布饼图数据
        List<String> names = new ArrayList<>();
        List<Double> rates = new ArrayList<>();
        List<Integer> calledCounts = new ArrayList<>();
        List<Integer> answeredCounts = new ArrayList<>();

        for (Map<String, Object> item : ranking) {
            names.add((String) item.get("name"));
            rates.add((Double) item.get("answerRate"));
            calledCounts.add((Integer) item.get("totalCalled"));
            answeredCounts.add((Integer) item.get("totalAnswered"));
        }

        chartData.put("names", names);
        chartData.put("answerRates", rates);
        chartData.put("calledCounts", calledCounts);
        chartData.put("answeredCounts", answeredCounts);

        return chartData;
    }
}
