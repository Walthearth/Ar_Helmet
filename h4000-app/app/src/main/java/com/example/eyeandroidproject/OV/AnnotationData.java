package com.example.eyeandroidproject.OV;

import java.util.List;

/**
 * 标注数据模型
 */
public class AnnotationData {
    private String action;  // draw, clear, undo, bind-object, update-object
    private String toolType;  // pen, rectangle, arrow, text, object-track
    private List<AnnotationPoint> points;
    private String color;
    private Integer strokeWidth;
    private String text;
    private Integer fontSize;
    private Long timestamp;
    
    // 空间定位标注相关字段
    private String objectId;  // 绑定的物体ID
    private BoundingBox bbox;  // 物体边界框
    private AnnotationPoint relativePosition;  // 相对于物体的位置（归一化坐标）

    public static class AnnotationPoint {
        private double x;  // 归一化坐标 0-1
        private double y;  // 归一化坐标 0-1

        public AnnotationPoint() {}

        public AnnotationPoint(double x, double y) {
            this.x = x;
            this.y = y;
        }

        public double getX() {
            return x;
        }

        public void setX(double x) {
            this.x = x;
        }

        public double getY() {
            return y;
        }

        public void setY(double y) {
            this.y = y;
        }
    }
    
    /**
     * 边界框（用于物体跟踪）
     */
    public static class BoundingBox {
        private double x;  // 归一化坐标 0-1
        private double y;  // 归一化坐标 0-1
        private double width;  // 归一化宽度 0-1
        private double height;  // 归一化高度 0-1

        public BoundingBox() {}

        public BoundingBox(double x, double y, double width, double height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public double getX() {
            return x;
        }

        public void setX(double x) {
            this.x = x;
        }

        public double getY() {
            return y;
        }

        public void setY(double y) {
            this.y = y;
        }

        public double getWidth() {
            return width;
        }

        public void setWidth(double width) {
            this.width = width;
        }

        public double getHeight() {
            return height;
        }

        public void setHeight(double height) {
            this.height = height;
        }
    }

    // Getters and Setters
    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getToolType() {
        return toolType;
    }

    public void setToolType(String toolType) {
        this.toolType = toolType;
    }

    public List<AnnotationPoint> getPoints() {
        return points;
    }

    public void setPoints(List<AnnotationPoint> points) {
        this.points = points;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Integer getStrokeWidth() {
        return strokeWidth;
    }

    public void setStrokeWidth(Integer strokeWidth) {
        this.strokeWidth = strokeWidth;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Integer getFontSize() {
        return fontSize;
    }

    public void setFontSize(Integer fontSize) {
        this.fontSize = fontSize;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public BoundingBox getBbox() {
        return bbox;
    }

    public void setBbox(BoundingBox bbox) {
        this.bbox = bbox;
    }

    public AnnotationPoint getRelativePosition() {
        return relativePosition;
    }

    public void setRelativePosition(AnnotationPoint relativePosition) {
        this.relativePosition = relativePosition;
    }
}

