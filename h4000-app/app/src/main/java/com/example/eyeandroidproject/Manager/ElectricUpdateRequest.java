package com.example.eyeandroidproject.Manager;

import java.io.Serializable;

public class ElectricUpdateRequest implements Serializable {

    private Integer electricId;
    private Integer electricPlug;
    private Integer voltageValue;
    private Integer overheatingPhenomenon;
    private Integer electricFan;
    private String createTime;
    private String updateTime;
    private Integer previousTaskId;
    private String remark;
    private Integer userId;
    private String photoUrl;
    private Integer isDelete;
    private Integer taskType;
    private Integer previousTaskType;

    private Integer electricNormalNum;

    private Integer electricExceptionNum;

    private Integer electricIsNormal;

    public Integer getElectricNormalNum() {
        return electricNormalNum;
    }

    public void setElectricNormalNum(Integer electricNormalNum) {
        this.electricNormalNum = electricNormalNum;
    }

    public Integer getElectricExceptionNum() {
        return electricExceptionNum;
    }

    public void setElectricExceptionNum(Integer electricExceptionNum) {
        this.electricExceptionNum = electricExceptionNum;
    }

    public Integer getElectricIsNormal() {
        return electricIsNormal;
    }

    public void setElectricIsNormal(Integer electricIsNormal) {
        this.electricIsNormal = electricIsNormal;
    }

    // 无参构造函数
    public ElectricUpdateRequest() {
    }

    public ElectricUpdateRequest(Integer electricId, Integer electricPlug, Integer voltageValue, Integer overheatingPhenomenon, Integer electricFan, String createTime, String updateTime, Integer previousTaskId, Integer nextTaskType, String remark, Integer userId, String photoUrl, Integer isDelete, Integer taskType, Integer previousTaskType, Integer electricNormalNum, Integer electricExceptionNum, Integer electricIsNormal) {
        this.electricId = electricId;
        this.electricPlug = electricPlug;
        this.voltageValue = voltageValue;
        this.overheatingPhenomenon = overheatingPhenomenon;
        this.electricFan = electricFan;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.previousTaskId = previousTaskId;
        this.remark = remark;
        this.userId = userId;
        this.photoUrl = photoUrl;
        this.isDelete = isDelete;
        this.taskType = taskType;
        this.previousTaskType = previousTaskType;
        this.electricNormalNum = electricNormalNum;
        this.electricExceptionNum = electricExceptionNum;
        this.electricIsNormal = electricIsNormal;
    }

    // Getter and Setter methods
    public Integer getElectricId() { return electricId; }
    public void setElectricId(Integer electricId) { this.electricId = electricId; }

    public Integer getElectricPlug() { return electricPlug; }
    public void setElectricPlug(Integer electricPlug) { this.electricPlug = electricPlug; }

    public Integer getVoltageValue() { return voltageValue; }
    public void setVoltageValue(Integer voltageValue) { this.voltageValue = voltageValue; }

    public Integer getOverheatingPhenomenon() { return overheatingPhenomenon; }
    public void setOverheatingPhenomenon(Integer overheatingPhenomenon) { this.overheatingPhenomenon = overheatingPhenomenon; }

    public Integer getElectricFan() { return electricFan; }
    public void setElectricFan(Integer electricFan) { this.electricFan = electricFan; }

    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }

    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

    public Integer getPreviousTaskId() { return previousTaskId; }
    public void setPreviousTaskId(Integer previousTaskId) { this.previousTaskId = previousTaskId; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public Integer getIsDelete() { return isDelete; }
    public void setIsDelete(Integer isDelete) { this.isDelete = isDelete; }

    public Integer getTaskType() { return taskType; }
    public void setTaskType(Integer taskType) { this.taskType = taskType; }

    public Integer getPreviousTaskType() { return previousTaskType; }
    public void setPreviousTaskType(Integer previousTaskType) { this.previousTaskType = previousTaskType; }


    @Override
    public String toString() {
        return "ElectricUpdateRequest{" +
                "electricId=" + electricId +
                ", electricPlug=" + electricPlug +
                ", voltageValue=" + voltageValue +
                ", overheatingPhenomenon=" + overheatingPhenomenon +
                ", electricFan=" + electricFan +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", previousTaskId=" + previousTaskId +
                ", remark='" + remark + '\'' +
                ", userId=" + userId +
                ", photoUrl='" + photoUrl + '\'' +
                ", isDelete=" + isDelete +
                ", taskType=" + taskType +
                ", previousTaskType=" + previousTaskType +
                ", electricNormalNum=" + electricNormalNum +
                ", electricExceptionNum=" + electricExceptionNum +
                ", electricIsNormal=" + electricIsNormal +
                '}';
    }
}