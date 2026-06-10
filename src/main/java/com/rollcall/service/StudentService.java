package com.rollcall.service;

import com.rollcall.dao.StudentDao;
import com.rollcall.dao.StudentDaoJDBCImpl;
import com.rollcall.model.Student;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生管理业务逻辑
 *
 * @version 1.0
 */
public class StudentService {

    private final StudentDao studentDao = new StudentDaoJDBCImpl();

    /**
     * 获取所有学生
     */
    public List<Student> getAllStudents(int userId) {
        return studentDao.findAllByUserId(userId);
    }

    /**
     * 根据 ID 获取学生
     */
    public Student getStudentById(int id, int userId) {
        return studentDao.findById(id);
    }

    /**
     * 添加学生
     */
    public int addStudent(Student student, int userId) {
        if (student.getStudentNo() == null || student.getStudentNo().isEmpty()) {
            return -1;
        }
        if (student.getName() == null || student.getName().isEmpty()) {
            return -1;
        }
        Student exist = studentDao.findByStudentNoAndUserId(student.getStudentNo(), userId);
        if (exist != null) {
            return -2;  // 学号已存在
        }
        return studentDao.insertWithUserId(student, userId);
    }

    /**
     * 更新学生
     */
    public int updateStudent(Student student) {
        return studentDao.update(student);
    }

    /**
     * 删除学生
     */
    public int deleteStudent(int id, int userId) {
        return studentDao.deleteById(id);
    }

    /**
     * Excel 批量导入学生
     * 返回 Map: { "count": int, "message": String, "skippedNos": List<String>, "headerError": String }
     */
    public java.util.Map<String, Object> importFromExcel(InputStream is, String fileName, int userId) {
        java.util.Map<String, Object> resultMap = new java.util.LinkedHashMap<>();
        try {
            com.rollcall.util.ExcelUtil.ImportResult importResult =
                    com.rollcall.util.ExcelUtil.importStudents(is, fileName);

            // 表头错误（致命错误，直接返回）
            if (importResult.headerError != null) {
                resultMap.put("count", -1);
                resultMap.put("headerError", importResult.headerError);
                resultMap.put("message", importResult.headerError);
                return resultMap;
            }

            List<Student> students = importResult.students;
            if (students.isEmpty()) {
                resultMap.put("count", 0);
                resultMap.put("skippedCount", importResult.skippedCount);
                resultMap.put("skippedNos", importResult.skippedNos);
                resultMap.put("message", importResult.message);
                return resultMap;
            }

            // 过滤当前用户已存在的学号（同一用户下学号不能重复）
            List<String> duplicateNos = new ArrayList<>();
            List<Student> newStudents = new ArrayList<>();
            for (Student s : students) {
                Student exist = studentDao.findByStudentNoAndUserId(s.getStudentNo(), userId);
                if (exist != null) {
                    duplicateNos.add(s.getStudentNo() + "(" + s.getName() + ")");
                } else {
                    newStudents.add(s);
                }
            }

            int successCount = 0;
            List<String> dbFailedNos = new ArrayList<>();
            if (!newStudents.isEmpty()) {
                int[] results = studentDao.batchInsertWithUserId(newStudents, userId);
                for (int i = 0; i < results.length; i++) {
                    if (results[i] > 0) {
                        successCount++;
                    } else {
                        // 数据库插入失败（通常是跨用户唯一约束冲突）
                        Student s = newStudents.get(i);
                        dbFailedNos.add(s.getStudentNo() + "(" + s.getName() + ")");
                    }
                }
            }

            // 合并所有跳过项
            List<String> allSkipped = new ArrayList<>(importResult.skippedNos);
            allSkipped.addAll(duplicateNos);
            allSkipped.addAll(dbFailedNos);
            int totalSkipped = importResult.skippedCount + duplicateNos.size() + dbFailedNos.size();

            // 构建基于实际结果的消息
            StringBuilder msg = new StringBuilder();
            msg.append("成功导入 ").append(successCount).append(" 人");
            if (totalSkipped > 0) {
                msg.append("，跳过 ").append(totalSkipped).append(" 人");
                java.util.List<String> parts = new java.util.ArrayList<>();
                if (importResult.skippedCount > 0) {
                    parts.add(importResult.skippedCount + " 人学号不为12位");
                }
                if (duplicateNos.size() > 0) {
                    parts.add(duplicateNos.size() + " 人已存在");
                }
                if (dbFailedNos.size() > 0) {
                    parts.add(dbFailedNos.size() + " 人因数据库约束导入失败");
                }
                msg.append("（").append(String.join("，", parts)).append("）");
            }

            resultMap.put("count", successCount);
            resultMap.put("skippedCount", totalSkipped);
            resultMap.put("skippedNos", allSkipped);
            resultMap.put("message", msg.toString());
            return resultMap;
        } catch (Exception e) {
            e.printStackTrace();
            resultMap.put("count", -1);
            resultMap.put("message", "导入异常: " + e.getMessage());
            return resultMap;
        }
    }

    /**
     * 批量删除学生
     */
    public int batchDeleteStudents(List<Integer> ids, int userId) {
        if (ids == null || ids.isEmpty()) return 0;
        return studentDao.batchDelete(ids);
    }

    /**
     * 获取学生总数
     */
    public int getStudentCount(int userId) {
        return studentDao.countByUserId(userId);
    }
}
