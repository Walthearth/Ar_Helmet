package com.example.eyeandroidproject.OV.checkRecord;

import java.util.List;

//巡检记录查询
public class InspectionRecordDTO {
    private Integer totalCount;
    private Integer normalCount;

    private Integer abnormalCount;

    private List<InspectionProcessDTO> inspectionRecordList;

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public Integer getNormalCount() {
        return normalCount;
    }

    public void setNormalCount(Integer normalCount) {
        this.normalCount = normalCount;
    }

    public Integer getAbnormalCount() {
        return abnormalCount;
    }

    public void setAbnormalCount(Integer abnormalCount) {
        this.abnormalCount = abnormalCount;
    }

    public List<InspectionProcessDTO> getInspectionRecordList() {
        return inspectionRecordList;
    }

    public void setInspectionRecordList(List<InspectionProcessDTO> inspectionRecordList) {
        this.inspectionRecordList = inspectionRecordList;
    }

    public InspectionRecordDTO(Integer totalCount, Integer normalCount, Integer abnormalCount, List<InspectionProcessDTO> inspectionRecordList) {
        this.totalCount = totalCount;
        this.normalCount = normalCount;
        this.abnormalCount = abnormalCount;
        this.inspectionRecordList = inspectionRecordList;
    }

    @Override
    public String toString() {
        return "InspectionRecordDTO{" +
                "totalCount=" + totalCount +
                ", normalCount=" + normalCount +
                ", abnormalCount=" + abnormalCount +
                ", inspectionRecordList=" + inspectionRecordList +
                '}';
    }
}
