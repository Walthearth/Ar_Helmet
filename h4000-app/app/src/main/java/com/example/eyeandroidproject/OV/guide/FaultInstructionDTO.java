package com.example.eyeandroidproject.OV.guide;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class FaultInstructionDTO implements Serializable {

    @SerializedName("faultId")
    private int faultId;

    @SerializedName("faultDescription")
    private String faultDescription;

    @SerializedName("causeAnalysis")
    private String causeAnalysis;

    /**
     * 后端字段 step 实际存储处理措施
     */
    @SerializedName("step")
    private String measures;

    public int getFaultId() {
        return faultId;
    }

    public void setFaultId(int faultId) {
        this.faultId = faultId;
    }

    public String getFaultDescription() {
        return faultDescription;
    }

    public void setFaultDescription(String faultDescription) {
        this.faultDescription = faultDescription;
    }

    public String getCauseAnalysis() {
        return causeAnalysis;
    }

    public void setCauseAnalysis(String causeAnalysis) {
        this.causeAnalysis = causeAnalysis;
    }

    public String getMeasures() {
        return measures;
    }

    public void setMeasures(String measures) {
        this.measures = measures;
    }
}



