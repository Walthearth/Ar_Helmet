package com.example.eyeandroidproject.OV;
import com.google.gson.annotations.SerializedName;

import java.time.LocalDateTime;

public class UserDTO {

    private Integer id;

    private String userName;

    private String identity;

    private String createTime;

    private String token;

    private String displayName;

    private String deviceType;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getIdentity() {
        return identity;
    }

    public void setIdentity(String identity) {
        this.identity = identity;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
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

    public UserDTO(Integer id, String userName, String identity, String createTime, String token, String displayName, String deviceType) {
        this.id = id;
        this.userName = userName;
        this.identity = identity;
        this.createTime = createTime;
        this.token = token;
        this.displayName = displayName;
        this.deviceType = deviceType;
    }

    @Override
    public String toString() {
        return "UserDTO{" +
                "id=" + id +
                ", userName='" + userName + '\'' +
                ", identity='" + identity + '\'' +
                ", createTime='" + createTime + '\'' +
                ", token='" + token + '\'' +
                ", displayName='" + displayName + '\'' +
                ", deviceType='" + deviceType + '\'' +
                '}';
    }
}