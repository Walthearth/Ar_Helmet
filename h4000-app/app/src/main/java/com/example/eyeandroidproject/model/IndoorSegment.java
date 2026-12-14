package com.example.eyeandroidproject.model;

/**
 * 描述室内地图中两个节点的连线
 */
public class IndoorSegment {
    private final String startId;
    private final String endId;

    public IndoorSegment(String startId, String endId) {
        this.startId = startId;
        this.endId = endId;
    }

    public String getStartId() {
        return startId;
    }

    public String getEndId() {
        return endId;
    }
}


