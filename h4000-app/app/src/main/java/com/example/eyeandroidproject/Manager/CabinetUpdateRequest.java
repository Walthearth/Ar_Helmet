package com.example.eyeandroidproject.Manager;

public class CabinetUpdateRequest {
    private int cabinetId;
    private int fanCabinet;
    private int nameplate;
    private int deviceConnection;
    private int cabinetDoorPanel;
    private int cableFastening;
    private int groundingUnit;
    private String createTime;
    private String updateTime;
    private int previousTaskId;
    private String remark;
    private int userId;
    private String photoUrl;
    private int isDelete;
    private int taskType;
    private int previousTaskType;

    private Integer cabinetNormalNum;

    private Integer cabinetExceptionNum;

    private Integer cabinetIsNormal;


    @Override
    public String toString() {
        return "CabinetUpdateRequest{" +
                "cabinetId=" + cabinetId +
                ", fanCabinet=" + fanCabinet +
                ", nameplate=" + nameplate +
                ", deviceConnection=" + deviceConnection +
                ", cabinetDoorPanel=" + cabinetDoorPanel +
                ", cableFastening=" + cableFastening +
                ", groundingUnit=" + groundingUnit +
                ", createTime='" + createTime + '\'' +
                ", updateTime='" + updateTime + '\'' +
                ", previousTaskId=" + previousTaskId +
                ", remark='" + remark + '\'' +
                ", userId=" + userId +
                ", photoUrl='" + photoUrl + '\'' +
                ", isDelete=" + isDelete +
                ", taskType=" + taskType +
                ", previousTaskType=" + previousTaskType +
                ", cabinetNormalNum=" + cabinetNormalNum +
                ", cabinetExceptionNum=" + cabinetExceptionNum +
                ", cabinetIsNormal=" + cabinetIsNormal +
                '}';
    }

    // 构造函数
    public CabinetUpdateRequest() {}

    // Getter和Setter方法
    public int getCabinetId() {
        return cabinetId;
    }

    public void setCabinetId(int cabinetId) {
        this.cabinetId = cabinetId;
    }

    public int getFanCabinet() {
        return fanCabinet;
    }

    public void setFanCabinet(int fanCabinet) {
        this.fanCabinet = fanCabinet;
    }

    public int getNameplate() {
        return nameplate;
    }

    public void setNameplate(int nameplate) {
        this.nameplate = nameplate;
    }

    public int getDeviceConnection() {
        return deviceConnection;
    }

    public void setDeviceConnection(int deviceConnection) {
        this.deviceConnection = deviceConnection;
    }

    public int getCabinetDoorPanel() {
        return cabinetDoorPanel;
    }

    public void setCabinetDoorPanel(int cabinetDoorPanel) {
        this.cabinetDoorPanel = cabinetDoorPanel;
    }

    public int getCableFastening() {
        return cableFastening;
    }

    public void setCableFastening(int cableFastening) {
        this.cableFastening = cableFastening;
    }

    public int getGroundingUnit() {
        return groundingUnit;
    }

    public void setGroundingUnit(int groundingUnit) {
        this.groundingUnit = groundingUnit;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public int getPreviousTaskId() {
        return previousTaskId;
    }

    public void setPreviousTaskId(int previousTaskId) {
        this.previousTaskId = previousTaskId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public int getIsDelete() {
        return isDelete;
    }

    public void setIsDelete(int isDelete) {
        this.isDelete = isDelete;
    }

    public int getTaskType() {
        return taskType;
    }

    public void setTaskType(int taskType) {
        this.taskType = taskType;
    }

    public int getPreviousTaskType() {
        return previousTaskType;
    }

    public void setPreviousTaskType(int previousTaskType) {
        this.previousTaskType = previousTaskType;
    }

    public Integer getCabinetNormalNum() {
        return cabinetNormalNum;
    }

    public void setCabinetNormalNum(Integer cabinetNormalNum) {
        this.cabinetNormalNum = cabinetNormalNum;
    }

    public Integer getCabinetExceptionNum() {
        return cabinetExceptionNum;
    }

    public void setCabinetExceptionNum(Integer cabinetExceptionNum) {
        this.cabinetExceptionNum = cabinetExceptionNum;
    }

    public Integer getCabinetIsNormal() {
        return cabinetIsNormal;
    }

    public void setCabinetIsNormal(Integer cabinetIsNormal) {
        this.cabinetIsNormal = cabinetIsNormal;
    }
}
