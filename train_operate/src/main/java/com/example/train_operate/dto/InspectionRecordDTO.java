package com.example.train_operate.dto;

import com.alibaba.druid.support.spring.stat.annotation.Stat;
import lombok.Data;

import java.util.List;

@Data
public class InspectionRecordDTO {

    private Integer totalCount;
    private Integer normalCount;
    private Integer abnormalCount;

    private List<TaskDetailDTO> inspectionRecordList;
}
