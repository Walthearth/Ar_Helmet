package com.example.eyeandroidproject.OV;

public class LoginDTO {
    private String userName;
    private String password;
    private String deviceType;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getDeviceType() {
        return deviceType;
    }


    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public LoginDTO(String userName, String password, String deviceType) {
        this.userName = userName;
        this.password = password;
        this.deviceType = deviceType;
    }

    @Override
    public String toString() {
        return "LoginDTO{" +
                "userName='" + userName + '\'' +
                ", password='" + password + '\'' +
                ", deviceType='" + deviceType + '\'' +
                '}';
    }
}
