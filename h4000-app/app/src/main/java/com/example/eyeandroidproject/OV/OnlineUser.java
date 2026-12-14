package com.example.eyeandroidproject.OV;

public class OnlineUser {
    private String userId;
    private String username;
    private String displayName;
    private String deviceType;
    private String callStatus;

    public OnlineUser() {
    }

    public OnlineUser(String userId, String username, String displayName, String deviceType, String callStatus) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
        this.deviceType = deviceType;
        this.callStatus = callStatus;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public String getCallStatus() {
        return callStatus;
    }

    public void setCallStatus(String callStatus) {
        this.callStatus = callStatus;
    }

    public String getStatusText() {
        if (callStatus == null) return "离线";
        switch (callStatus) {
            case "IDLE":
                return "空闲";
            case "CALLING":
                return "呼叫中";
            case "IN_CALL":
                return "通话中";
            default:
                return callStatus;
        }
    }

    public String getDeviceTypeText() {
        if ("WEB".equals(deviceType)) {
            return "💻 Web端";
        } else if ("ANDROID".equals(deviceType)) {
            return "📱 Android";
        }
        return deviceType;
    }
}

