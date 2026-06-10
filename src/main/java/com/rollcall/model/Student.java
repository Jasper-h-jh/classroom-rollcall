package com.rollcall.model;

/**
 * 学生实体类
 * 对应数据库 student 表
 *
 * @version 1.0
 */
public class Student {
    private int id;
    private String studentNo;      // 学号
    private String name;            // 姓名
    private String className;       // 班级
    private int totalCalled;        // 累计点名次数
    private int totalAnswered;      // 累计回答次数
    private String createdAt;       // 创建时间

    public Student() {}

    public Student(String studentNo, String name, String className) {
        this.studentNo = studentNo;
        this.name = name;
        this.className = className;
    }

    // ============ Getters & Setters ============

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public int getTotalCalled() {
        return totalCalled;
    }

    public void setTotalCalled(int totalCalled) {
        this.totalCalled = totalCalled;
    }

    public int getTotalAnswered() {
        return totalAnswered;
    }

    public void setTotalAnswered(int totalAnswered) {
        this.totalAnswered = totalAnswered;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 计算回答率
     * @return 回答率 (0.0 ~ 1.0)，若未被点名则返回0
     */
    public double getAnswerRate() {
        if (totalCalled == 0) {
            return 0.0;
        }
        return (double) totalAnswered / totalCalled;
    }

    @Override
    public String toString() {
        return "Student{" +
                "id=" + id +
                ", studentNo='" + studentNo + '\'' +
                ", name='" + name + '\'' +
                ", className='" + className + '\'' +
                ", totalCalled=" + totalCalled +
                ", totalAnswered=" + totalAnswered +
                '}';
    }
}
