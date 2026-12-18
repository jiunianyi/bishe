package com.beshe.dorm.entity;

import java.util.Date;

public class StudentInfo {

    private Integer studentId;
    private String studentNo;
    private String name;
    private Integer gender;
    private String className;
    private Integer roomId;
    private Integer bedNo;
    private Integer bedConfirmed;

    public Integer getBedNo() { return bedNo; }
    public void setBedNo(Integer bedNo) { this.bedNo = bedNo; }
    public Integer getBedConfirmed() { return bedConfirmed; }
    public void setBedConfirmed(Integer bedConfirmed) { this.bedConfirmed = bedConfirmed; }

    private Integer userId;
    private Date checkinTime;
    private Integer status;
    private Date createTime;

    public Integer getStudentId() {
        return studentId;
    }

    public void setStudentId(Integer studentId) {
        this.studentId = studentId;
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

    public Integer getGender() {
        return gender;
    }

    public void setGender(Integer gender) {
        this.gender = gender;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public Integer getRoomId() {
        return roomId;
    }

    public void setRoomId(Integer roomId) {
        this.roomId = roomId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Date getCheckinTime() {
        return checkinTime;
    }

    public void setCheckinTime(Date checkinTime) {
        this.checkinTime = checkinTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
