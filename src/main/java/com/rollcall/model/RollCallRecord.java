package com.rollcall.model;

/**
 * 点名记录实体类
 * 对应数据库 roll_call_record 表
 *
 * @version 1.0
 */
public class RollCallRecord {
    private int id;
    private int studentId;         // 学生ID（外键）
    private String studentName;    // 学生姓名（关联查询用）
    private String studentNo;      // 学号（关联查询用）
    private String calledTime;     // 点名时间
    private boolean answered;      // 是否回答
    private String note;           // 备注

    public RollCallRecord() {}

    public RollCallRecord(int studentId, boolean answered) {
        this.studentId = studentId;
        this.answered = answered;
    }

    // ============ Getters & Setters ============

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getCalledTime() {
        return calledTime;
    }

    public void setCalledTime(String calledTime) {
        this.calledTime = calledTime;
    }

    public boolean isAnswered() {
        return answered;
    }

    public void setAnswered(boolean answered) {
        this.answered = answered;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    @Override
    public String toString() {
        return "RollCallRecord{" +
                "id=" + id +
                ", studentId=" + studentId +
                ", answered=" + answered +
                ", calledTime='" + calledTime + '\'' +
                '}';
    }
}
