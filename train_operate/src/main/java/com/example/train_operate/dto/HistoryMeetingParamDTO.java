package com.example.train_operate.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class HistoryMeetingParamDTO {
    private Long roomId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer pageNumber;
}
