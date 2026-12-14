package com.example.eyeandroidproject.OV;

import java.util.Map;

/**
 * WebRTC 信令消息
 */
public class SignalMessage {
    private String type;
    private String roomId;
    private String senderId;
    private String targetId;
    private Map<String, Object> data;

    public SignalMessage() {
    }

    public SignalMessage(String type, String roomId, String senderId) {
        this.type = type;
        this.roomId = roomId;
        this.senderId = senderId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public Map<String, Object> getData() {
        return data;
    }

    public void setData(Map<String, Object> data) {
        this.data = data;
    }
}


