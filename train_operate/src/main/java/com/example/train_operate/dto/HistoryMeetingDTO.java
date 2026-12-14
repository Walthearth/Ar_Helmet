package com.example.train_operate.dto;

import lombok.Data;

@Data
public class HistoryMeetingDTO {
    private String RequestId;
    private Integer CompID;
    private String SecretKey;
    private Long RoomId;
    private Long StartTime;
    private Long EndTime;
    private Integer PageNumber;
    private Integer PageSize;
}
