package com.example.eyeandroidproject.OV.guide;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.List;

public class GuideStepDTO implements Serializable {

    @SerializedName("id")
    private int id;

    @SerializedName("step")
    private int step;

    @SerializedName("stepName")
    private String stepName;

    @SerializedName("content")
    private String content;

    @SerializedName("arGuidance")
    private String arGuidance;

    @SerializedName("judgement")
    private String judgement;

    @SerializedName("evidence")
    private String evidence;

    @SerializedName("photoUrl")
    private String photoUrl;

    @SerializedName("photoUrlList")
    private List<String> photoUrlList;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStep() {
        return step;
    }

    public void setStep(int step) {
        this.step = step;
    }

    public String getStepName() {
        return stepName;
    }

    public void setStepName(String stepName) {
        this.stepName = stepName;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getArGuidance() {
        return arGuidance;
    }

    public void setArGuidance(String arGuidance) {
        this.arGuidance = arGuidance;
    }

    public String getJudgement() {
        return judgement;
    }

    public void setJudgement(String judgement) {
        this.judgement = judgement;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public List<String> getPhotoUrlList() {
        return photoUrlList;
    }

    public void setPhotoUrlList(List<String> photoUrlList) {
        this.photoUrlList = photoUrlList;
    }
}



