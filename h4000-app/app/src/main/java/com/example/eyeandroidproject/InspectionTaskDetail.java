package com.example.eyeandroidproject;

public class InspectionTaskDetail {
    public String taskName;
    public String taskDescription;
    public String status;
    public String result;
    
    public InspectionTaskDetail(String taskName, String taskDescription, String status, String result) {
        this.taskName = taskName;
        this.taskDescription = taskDescription;
        this.status = status;
        this.result = result;
    }
}
