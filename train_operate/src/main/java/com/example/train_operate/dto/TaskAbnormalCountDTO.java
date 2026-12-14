package com.example.train_operate.dto;

import lombok.Data;

@Data
public class TaskAbnormalCountDTO {
    Integer cabinetAbnormalCount;
    Integer electricAbnormalCount;
    Integer hostAbnormalCount;
    Integer networkAbnormalCount;
    Integer experimentAbnormalCount;
}
