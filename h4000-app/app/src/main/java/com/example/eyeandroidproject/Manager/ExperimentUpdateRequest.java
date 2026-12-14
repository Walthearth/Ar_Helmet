package com.example.eyeandroidproject.Manager;

import java.io.Serializable;

public class ExperimentUpdateRequest implements Serializable {

    private Integer experimentId;
    private Integer preparationStatus;
    private Integer counterLabel;
    private Integer automaticSwitching;
    private Integer equipmentDiagram;
    private Integer deviceConnection;
    private Integer alarmWindow;
    private String createTime;
    private String updateTime;
    private Integer previousTaskId;
    private String remark;
    private Integer userId;
    private String photoUrl;
    private Integer isDelete;
    private Integer taskType;
    private Integer previousTaskType;
    private Integer experimentNormalNum;

    private Integer experimentExceptionNum;

    private Integer experimentIsNormal;


    public ExperimentUpdateRequest(Integer experimentId, Integer preparationStatus, Integer counterLabel, Integer automaticSwitching, Integer equipmentDiagram, Integer deviceConnection, Integer alarmWindow, String createTime, String updateTime, Integer previousTaskId, String remark, Integer userId, String photoUrl, Integer isDelete, Integer taskType, Integer previousTaskType, Integer nextTaskType, Integer experimentNormalNum, Integer experimentExceptionNum, Integer experimentIsNormal) {
        this.experimentId = experimentId;
        this.preparationStatus = preparationStatus;
        this.counterLabel = counterLabel;
        this.automaticSwitching = automaticSwitching;
        this.equipmentDiagram = equipmentDiagram;
        this.deviceConnection = deviceConnection;
        this.alarmWindow = alarmWindow;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.previousTaskId = previousTaskId;
        this.remark = remark;
        this.userId = userId;
        this.photoUrl = photoUrl;
        this.isDelete = isDelete;
        this.taskType = taskType;
        this.previousTaskType = previousTaskType;
        this.experimentNormalNum = experimentNormalNum;
        this.experimentExceptionNum = experimentExceptionNum;
        this.experimentIsNormal = experimentIsNormal;
    }

    public Integer getExperimentNormalNum() {
        return experimentNormalNum;
    }

    public void setExperimentNormalNum(Integer experimentNormalNum) {
        this.experimentNormalNum = experimentNormalNum;
    }

    public Integer getExperimentExceptionNum() {
        return experimentExceptionNum;
    }

    public void setExperimentExceptionNum(Integer experimentExceptionNum) {
        this.experimentExceptionNum = experimentExceptionNum;
    }

    public Integer getExperimentIsNormal() {
        return experimentIsNormal;
    }

    public void setExperimentIsNormal(Integer experimentIsNormal) {
        this.experimentIsNormal = experimentIsNormal;
    }

    // 无参构造函数
    public ExperimentUpdateRequest() {
    }



    // Getter and Setter methods
    public Integer getExperimentId() { return experimentId; }
    public void setExperimentId(Integer experimentId) { this.experimentId = experimentId; }

    public Integer getPreparationStatus() { return preparationStatus; }
    public void setPreparationStatus(Integer preparationStatus) { this.preparationStatus = preparationStatus; }

    public Integer getCounterLabel() { return counterLabel; }
    public void setCounterLabel(Integer counterLabel) { this.counterLabel = counterLabel; }

    public Integer getAutomaticSwitching() { return automaticSwitching; }
    public void setAutomaticSwitching(Integer automaticSwitching) { this.automaticSwitching = automaticSwitching; }

    public Integer getEquipmentDiagram() { return equipmentDiagram; }
    public void setEquipmentDiagram(Integer equipmentDiagram) { this.equipmentDiagram = equipmentDiagram; }

    public Integer getDeviceConnection() { return deviceConnection; }
    public void setDeviceConnection(Integer deviceConnection) { this.deviceConnection = deviceConnection; }

    public Integer getAlarmWindow() { return alarmWindow; }
    public void setAlarmWindow(Integer alarmWindow) { this.alarmWindow = alarmWindow; }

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
        return "ExperimentUpdateRequest{" +
                "experimentId=" + experimentId +
                ", preparationStatus=" + preparationStatus +
                ", counterLabel=" + counterLabel +
                ", automaticSwitching=" + automaticSwitching +
                ", equipmentDiagram=" + equipmentDiagram +
                ", deviceConnection=" + deviceConnection +
                ", alarmWindow=" + alarmWindow +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", previousTaskId=" + previousTaskId +
                ", remark='" + remark + '\'' +
                ", userId=" + userId +
                ", photoUrl='" + photoUrl + '\'' +
                ", isDelete=" + isDelete +
                ", taskType=" + taskType +
                ", previousTaskType=" + previousTaskType +
                ", experimentNormalNum=" + experimentNormalNum +
                ", experimentExceptionNum=" + experimentExceptionNum +
                ", experimentIsNormal=" + experimentIsNormal +
                '}';
    }
}