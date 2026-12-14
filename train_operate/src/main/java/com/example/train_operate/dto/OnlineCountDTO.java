package com.example.train_operate.dto;

import lombok.Data;

@Data
public class OnlineCountDTO {
    private String RequestId;
    private Integer CompID;
    private String SecretKey;
    private String AppId;
    private String RoomIds;
}
