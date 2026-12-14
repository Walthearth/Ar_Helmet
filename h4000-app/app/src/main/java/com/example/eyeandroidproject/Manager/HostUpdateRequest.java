package com.example.eyeandroidproject.Manager;

import java.io.Serializable;

public class HostUpdateRequest implements Serializable {

    private Integer hostId;
    private Integer hostLight;
    private Integer maintenanceSoftware;
    private Integer fiberCommunicationStatus;
    private Integer networkCommunicationStatus;
    private Integer securityCommunicationStatus;
    private Integer responderCommunicationStatus;
    private String createTime;
    private String updateTime;
    private Integer previousTaskId;
    private String remark;
    private Integer userId;
    private String photoUrl;
    private Integer isDelete;
    private Integer taskType;
    private Integer previousTaskType;
    private Integer hostNormalNum;

    private Integer hostExceptionNum;

    private Integer hostIsNormal;


    // 无参构造函数
    public HostUpdateRequest() {
    }

    public HostUpdateRequest(Integer hostId, Integer maintenanceSoftware, Integer fiberCommunicationStatus, Integer networkCommunicationStatus, Integer securityCommunicationStatus, Integer responderCommunicationStatus, String createTime, String updateTime, Integer previousTaskId, String remark, Integer userId, String photoUrl, Integer isDelete, Integer taskType, Integer previousTaskType, Integer nextTaskType, Integer hostNormalNum, Integer hostExceptionNum, Integer hostIsNormal) {
        this.hostId = hostId;
        this.maintenanceSoftware = maintenanceSoftware;
        this.fiberCommunicationStatus = fiberCommunicationStatus;
        this.networkCommunicationStatus = networkCommunicationStatus;
        this.securityCommunicationStatus = securityCommunicationStatus;
        this.responderCommunicationStatus = responderCommunicationStatus;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.previousTaskId = previousTaskId;
        this.remark = remark;
        this.userId = userId;
        this.photoUrl = photoUrl;
        this.isDelete = isDelete;
        this.taskType = taskType;
        this.previousTaskType = previousTaskType;
        this.hostNormalNum = hostNormalNum;
        this.hostExceptionNum = hostExceptionNum;
        this.hostIsNormal = hostIsNormal;
    }

    public Integer getHostNormalNum() {
        return hostNormalNum;
    }

    public void setHostNormalNum(Integer hostNormalNum) {
        this.hostNormalNum = hostNormalNum;
    }

    public Integer getHostExceptionNum() {
        return hostExceptionNum;
    }

    public void setHostExceptionNum(Integer hostExceptionNum) {
        this.hostExceptionNum = hostExceptionNum;
    }

    public Integer getHostIsNormal() {
        return hostIsNormal;
    }

    public void setHostIsNormal(Integer hostIsNormal) {
        this.hostIsNormal = hostIsNormal;
    }

    // Getter and Setter methods
    public Integer getHostId() { return hostId; }
    public void setHostId(Integer hostId) { this.hostId = hostId; }

    public Integer getHostLight() { return hostLight; }
    public void setHostLight(Integer hostLight) { this.hostLight = hostLight; }

    public Integer getMaintenanceSoftware() { return maintenanceSoftware; }
    public void setMaintenanceSoftware(Integer maintenanceSoftware) { this.maintenanceSoftware = maintenanceSoftware; }

    public Integer getFiberCommunicationStatus() { return fiberCommunicationStatus; }
    public void setFiberCommunicationStatus(Integer fiberCommunicationStatus) { this.fiberCommunicationStatus = fiberCommunicationStatus; }

    public Integer getNetworkCommunicationStatus() { return networkCommunicationStatus; }
    public void setNetworkCommunicationStatus(Integer networkCommunicationStatus) { this.networkCommunicationStatus = networkCommunicationStatus; }

    public Integer getSecurityCommunicationStatus() { return securityCommunicationStatus; }
    public void setSecurityCommunicationStatus(Integer securityCommunicationStatus) { this.securityCommunicationStatus = securityCommunicationStatus; }

    public Integer getResponderCommunicationStatus() { return responderCommunicationStatus; }
    public void setResponderCommunicationStatus(Integer responderCommunicationStatus) { this.responderCommunicationStatus = responderCommunicationStatus; }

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
        return "HostUpdateRequest{" +
                "hostId=" + hostId +
                ", hostLight=" + hostLight +
                ", maintenanceSoftware=" + maintenanceSoftware +
                ", fiberCommunicationStatus=" + fiberCommunicationStatus +
                ", networkCommunicationStatus=" + networkCommunicationStatus +
                ", securityCommunicationStatus=" + securityCommunicationStatus +
                ", responderCommunicationStatus=" + responderCommunicationStatus +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", previousTaskId=" + previousTaskId +
                ", remark='" + remark + '\'' +
                ", userId=" + userId +
                ", photoUrl='" + photoUrl + '\'' +
                ", isDelete=" + isDelete +
                ", taskType=" + taskType +
                ", previousTaskType=" + previousTaskType +
                ", hostNormalNum=" + hostNormalNum +
                ", hostExceptionNum=" + hostExceptionNum +
                ", hostIsNormal=" + hostIsNormal +
                '}';
    }
}