package com.example.eyeandroidproject.OV.checkRecord;

import java.util.List;

public class InspectionProcessDTO {
    private Integer taskCount;
    private Integer normalTaskCount;
    private Integer abnormalTaskCount;
    private List<TaskDetailDTO> taskDetailList;

    public InspectionProcessDTO() {}

    public InspectionProcessDTO(Integer taskCount, Integer normalTaskCount, Integer abnormalTaskCount, List<TaskDetailDTO> taskDetailList) {
        this.taskCount = taskCount;
        this.normalTaskCount = normalTaskCount;
        this.abnormalTaskCount = abnormalTaskCount;
        this.taskDetailList = taskDetailList;
    }

    public Integer getTaskCount() {
        return taskCount;
    }

    public void setTaskCount(Integer taskCount) {
        this.taskCount = taskCount;
    }

    public Integer getNormalTaskCount() {
        return normalTaskCount;
    }

    public void setNormalTaskCount(Integer normalTaskCount) {
        this.normalTaskCount = normalTaskCount;
    }

    public Integer getAbnormalTaskCount() {
        return abnormalTaskCount;
    }

    public void setAbnormalTaskCount(Integer abnormalTaskCount) {
        this.abnormalTaskCount = abnormalTaskCount;
    }

    public List<TaskDetailDTO> getTaskDetailList() {
        return taskDetailList;
    }

    public void setTaskDetailList(List<TaskDetailDTO> taskDetailList) {
        this.taskDetailList = taskDetailList;
    }

    @Override
    public String toString() {
        return "InspectionProcessDTO{" +
                "taskCount=" + taskCount +
                ", normalTaskCount=" + normalTaskCount +
                ", abnormalTaskCount=" + abnormalTaskCount +
                ", taskDetailList=" + taskDetailList +
                '}';
    }
}

