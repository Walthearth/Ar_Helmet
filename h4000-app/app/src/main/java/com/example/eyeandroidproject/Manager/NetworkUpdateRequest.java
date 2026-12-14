package com.example.eyeandroidproject.Manager;

import java.io.Serializable;

public class NetworkUpdateRequest implements Serializable {

    private Integer networkId;
    private Integer switchLight;
    private Integer indicatorLight;
    private Integer opticalPort;
    private Integer electricalLight;
    private Integer wiring;
    private String createTime;
    private String updateTime;
    private Integer previousTaskId;
    private String remark;
    private Integer userId;
    private String photoUrl;
    private Integer isDelete;
    private Integer taskType;
    private Integer previousTaskType;
    private Integer networkNormalNum;

    private Integer networkExceptionNum;

    private Integer networkIsNormal;


    // 无参构造函数
    public NetworkUpdateRequest() {
    }

    public NetworkUpdateRequest(Integer networkId, Integer switchLight, Integer indicatorLight, Integer opticalPort, Integer electricalLight, Integer wiring, String createTime, String updateTime, Integer previousTaskId, String remark, Integer userId, String photoUrl, Integer isDelete, Integer taskType, Integer previousTaskType, Integer nextTaskType, Integer networkNormalNum, Integer networkExceptionNum, Integer networkIsNormal) {
        this.networkId = networkId;
        this.switchLight = switchLight;
        this.indicatorLight = indicatorLight;
        this.opticalPort = opticalPort;
        this.electricalLight = electricalLight;
        this.wiring = wiring;
        this.createTime = createTime;
        this.updateTime = updateTime;
        this.previousTaskId = previousTaskId;
        this.remark = remark;
        this.userId = userId;
        this.photoUrl = photoUrl;
        this.isDelete = isDelete;
        this.taskType = taskType;
        this.previousTaskType = previousTaskType;
        this.networkNormalNum = networkNormalNum;
        this.networkExceptionNum = networkExceptionNum;
        this.networkIsNormal = networkIsNormal;
    }

    public Integer getNetworkNormalNum() {
        return networkNormalNum;
    }

    public void setNetworkNormalNum(Integer networkNormalNum) {
        this.networkNormalNum = networkNormalNum;
    }

    public Integer getNetworkExceptionNum() {
        return networkExceptionNum;
    }

    public void setNetworkExceptionNum(Integer networkExceptionNum) {
        this.networkExceptionNum = networkExceptionNum;
    }

    public Integer getNetworkIsNormal() {
        return networkIsNormal;
    }

    public void setNetworkIsNormal(Integer networkIsNormal) {
        this.networkIsNormal = networkIsNormal;
    }

    // Getter and Setter methods
    public Integer getNetworkId() { return networkId; }
    public void setNetworkId(Integer networkId) { this.networkId = networkId; }

    public Integer getSwitchLight() { return switchLight; }
    public void setSwitchLight(Integer switchLight) { this.switchLight = switchLight; }

    public Integer getIndicatorLight() { return indicatorLight; }
    public void setIndicatorLight(Integer indicatorLight) { this.indicatorLight = indicatorLight; }

    public Integer getOpticalPort() { return opticalPort; }
    public void setOpticalPort(Integer opticalPort) { this.opticalPort = opticalPort; }

    public Integer getElectricalLight() { return electricalLight; }
    public void setElectricalLight(Integer electricalLight) { this.electricalLight = electricalLight; }

    public Integer getWiring() { return wiring; }
    public void setWiring(Integer wiring) { this.wiring = wiring; }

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
        return "NetworkUpdateRequest{" +
                "networkId=" + networkId +
                ", switchLight=" + switchLight +
                ", indicatorLight=" + indicatorLight +
                ", opticalPort=" + opticalPort +
                ", electricalLight=" + electricalLight +
                ", wiring=" + wiring +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", previousTaskId=" + previousTaskId +
                ", remark='" + remark + '\'' +
                ", userId=" + userId +
                ", photoUrl='" + photoUrl + '\'' +
                ", isDelete=" + isDelete +
                ", taskType=" + taskType +
                ", previousTaskType=" + previousTaskType +
                ", networkNormalNum=" + networkNormalNum +
                ", networkExceptionNum=" + networkExceptionNum +
                ", networkIsNormal=" + networkIsNormal +
                '}';
    }
}