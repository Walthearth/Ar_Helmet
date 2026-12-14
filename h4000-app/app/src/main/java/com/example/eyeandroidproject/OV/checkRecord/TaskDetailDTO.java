package com.example.eyeandroidproject.OV.checkRecord;

public class TaskDetailDTO {
    // 公共字段
    private Integer taskType;
    private Integer previousTaskId;
    private String remark;
    private Integer userId;
    private String photoUrl;
    private Integer isDelete;
    private Integer previousTaskType;
    private String createTime;
    private String updateTime;
    
    // 机柜相关字段
    private Integer cabinetId;
    private Integer fanCabinet;
    private Integer nameplate;
    private Integer deviceConnection;
    private Integer cabinetDoorPanel;
    private Integer cableFastening;
    private Integer groundingUnit;
    private Integer cabinetNormalNum;
    private Integer cabinetExceptionNum;
    private Integer cabinetIsNormal;
    
    // 电气相关字段
    private Integer electricId;
    private Integer electricPlug;
    private Integer voltageValue;
    private Integer overheatingPhenomenon;
    private Integer electricFan;
    private Integer electricNormalNum;
    private Integer electricExceptionNum;
    private Integer electricIsNormal;
    
    // 主机相关字段
    private Integer hostId;
    private Integer hostLight;
    private Integer maintenanceSoftware;
    private Integer fiberCommunicationStatus;
    private Integer networkCommunicationStatus;
    private Integer securityCommunicationStatus;
    private Integer responderCommunicationStatus;
    private Integer hostNormalNum;
    private Integer hostExceptionNum;
    private Integer hostIsNormal;
    
    // 网络相关字段
    private Integer networkId;
    private Integer switchLight;
    private Integer indicatorLight;
    private Integer opticalPort;
    private Integer electricalLight;
    private Integer wiring;
    private Integer networkNormalNum;
    private Integer networkExceptionNum;
    private Integer networkIsNormal;
    
    // 实验相关字段
    private Integer experimentId;
    private Integer preparationStatus;
    private Integer counterLabel;
    private Integer automaticSwitching;
    private Integer equipmentDiagram;
    private Integer alarmWindow;
    private Integer experimentNormalNum;
    private Integer experimentExceptionNum;
    private Integer experimentIsNormal;
    
    // 构造函数
    public TaskDetailDTO() {}
    
    // Getter和Setter方法
    public Integer getTaskType() { return taskType; }
    public void setTaskType(Integer taskType) { this.taskType = taskType; }
    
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
    
    public Integer getPreviousTaskType() { return previousTaskType; }
    public void setPreviousTaskType(Integer previousTaskType) { this.previousTaskType = previousTaskType; }
    
    public String getCreateTime() { return createTime; }
    public void setCreateTime(String createTime) { this.createTime = createTime; }
    
    public String getUpdateTime() { return updateTime; }
    public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }
    
    // 机柜相关getter和setter
    public Integer getCabinetId() { return cabinetId; }
    public void setCabinetId(Integer cabinetId) { this.cabinetId = cabinetId; }
    
    public Integer getFanCabinet() { return fanCabinet; }
    public void setFanCabinet(Integer fanCabinet) { this.fanCabinet = fanCabinet; }
    
    public Integer getNameplate() { return nameplate; }
    public void setNameplate(Integer nameplate) { this.nameplate = nameplate; }
    
    public Integer getDeviceConnection() { return deviceConnection; }
    public void setDeviceConnection(Integer deviceConnection) { this.deviceConnection = deviceConnection; }
    
    public Integer getCabinetDoorPanel() { return cabinetDoorPanel; }
    public void setCabinetDoorPanel(Integer cabinetDoorPanel) { this.cabinetDoorPanel = cabinetDoorPanel; }
    
    public Integer getCableFastening() { return cableFastening; }
    public void setCableFastening(Integer cableFastening) { this.cableFastening = cableFastening; }
    
    public Integer getGroundingUnit() { return groundingUnit; }
    public void setGroundingUnit(Integer groundingUnit) { this.groundingUnit = groundingUnit; }
    
    public Integer getCabinetNormalNum() { return cabinetNormalNum; }
    public void setCabinetNormalNum(Integer cabinetNormalNum) { this.cabinetNormalNum = cabinetNormalNum; }
    
    public Integer getCabinetExceptionNum() { return cabinetExceptionNum; }
    public void setCabinetExceptionNum(Integer cabinetExceptionNum) { this.cabinetExceptionNum = cabinetExceptionNum; }
    
    public Integer getCabinetIsNormal() { return cabinetIsNormal; }
    public void setCabinetIsNormal(Integer cabinetIsNormal) { this.cabinetIsNormal = cabinetIsNormal; }
    
    // 电气相关getter和setter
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
    
    public Integer getElectricNormalNum() { return electricNormalNum; }
    public void setElectricNormalNum(Integer electricNormalNum) { this.electricNormalNum = electricNormalNum; }
    
    public Integer getElectricExceptionNum() { return electricExceptionNum; }
    public void setElectricExceptionNum(Integer electricExceptionNum) { this.electricExceptionNum = electricExceptionNum; }
    
    public Integer getElectricIsNormal() { return electricIsNormal; }
    public void setElectricIsNormal(Integer electricIsNormal) { this.electricIsNormal = electricIsNormal; }
    
    // 主机相关getter和setter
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
    
    public Integer getHostNormalNum() { return hostNormalNum; }
    public void setHostNormalNum(Integer hostNormalNum) { this.hostNormalNum = hostNormalNum; }
    
    public Integer getHostExceptionNum() { return hostExceptionNum; }
    public void setHostExceptionNum(Integer hostExceptionNum) { this.hostExceptionNum = hostExceptionNum; }
    
    public Integer getHostIsNormal() { return hostIsNormal; }
    public void setHostIsNormal(Integer hostIsNormal) { this.hostIsNormal = hostIsNormal; }
    
    // 网络相关getter和setter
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
    
    public Integer getNetworkNormalNum() { return networkNormalNum; }
    public void setNetworkNormalNum(Integer networkNormalNum) { this.networkNormalNum = networkNormalNum; }
    
    public Integer getNetworkExceptionNum() { return networkExceptionNum; }
    public void setNetworkExceptionNum(Integer networkExceptionNum) { this.networkExceptionNum = networkExceptionNum; }
    
    public Integer getNetworkIsNormal() { return networkIsNormal; }
    public void setNetworkIsNormal(Integer networkIsNormal) { this.networkIsNormal = networkIsNormal; }
    
    // 实验相关getter和setter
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
    
    public Integer getAlarmWindow() { return alarmWindow; }
    public void setAlarmWindow(Integer alarmWindow) { this.alarmWindow = alarmWindow; }
    
    public Integer getExperimentNormalNum() { return experimentNormalNum; }
    public void setExperimentNormalNum(Integer experimentNormalNum) { this.experimentNormalNum = experimentNormalNum; }
    
    public Integer getExperimentExceptionNum() { return experimentExceptionNum; }
    public void setExperimentExceptionNum(Integer experimentExceptionNum) { this.experimentExceptionNum = experimentExceptionNum; }
    
    public Integer getExperimentIsNormal() { return experimentIsNormal; }
    public void setExperimentIsNormal(Integer experimentIsNormal) { this.experimentIsNormal = experimentIsNormal; }
}