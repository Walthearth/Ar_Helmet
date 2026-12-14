package com.example.train_operate.dto;

import lombok.Data;

import java.util.List;

@Data
public class TaskDetailDTO {
    private Integer taskCount;
    private Integer normalTaskCount;
    private Integer abnormalTaskCount;
    private String userName;

    /** 巡检可信度评分 0-100 */
    private Integer confidence;
    /** 可信度标签: 高/中/低 */
    private String confidenceLabel;
    /** 影响可信度的因素列表 */
    private List<String> confidenceFactors;

    private List<Object> taskDetailList;
}
