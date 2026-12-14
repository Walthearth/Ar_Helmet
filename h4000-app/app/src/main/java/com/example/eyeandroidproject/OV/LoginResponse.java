package com.example.eyeandroidproject.OV;

import java.io.Serializable;

public class LoginResponse<T> implements Serializable {
    //状态码
    private Integer code;

    //返回信息
    private String message;

    //数据
    private T data;

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public LoginResponse(Integer code, String massage, T data) {
        this.code = code;
        this.message = massage;
        this.data = data;
    }

    @Override
    public String toString() {
        return "LoginResponse{" +
                "code=" + code +
                ", massage='" + message + '\'' +
                ", data=" + data +
                '}';
    }
}
