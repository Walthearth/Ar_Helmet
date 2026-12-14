package com.example.eyeandroidproject.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import com.example.eyeandroidproject.OV.AnnotationData;

import java.util.ArrayList;
import java.util.List;

/**
 * 标注叠加层 View
 * 用于在视频上方显示标注
 */
public class AnnotationOverlayView extends View {
    private static final String TAG = "AnnotationOverlayView";
    
    private Paint paint;
    private List<Annotation> annotations;
    
    private static class Annotation {
        String toolType;
        List<AnnotationData.AnnotationPoint> points;
        int color;
        float strokeWidth;
        String text;
        float fontSize;
        
        // 空间定位标注相关
        String objectId;
        AnnotationData.BoundingBox bbox;
        AnnotationData.AnnotationPoint relativePosition;
        boolean isSpatial;
        
        Annotation(String toolType, List<AnnotationData.AnnotationPoint> points,
                   int color, float strokeWidth, String text, float fontSize) {
            this.toolType = toolType;
            this.points = points;
            this.color = color;
            this.strokeWidth = strokeWidth;
            this.text = text;
            this.fontSize = fontSize;
            this.isSpatial = false;
        }
        
        Annotation(String toolType, List<AnnotationData.AnnotationPoint> points,
                   int color, float strokeWidth, String text, float fontSize,
                   String objectId, AnnotationData.BoundingBox bbox,
                   AnnotationData.AnnotationPoint relativePosition) {
            this.toolType = toolType;
            this.points = points;
            this.color = color;
            this.strokeWidth = strokeWidth;
            this.text = text;
            this.fontSize = fontSize;
            this.objectId = objectId;
            this.bbox = bbox;
            this.relativePosition = relativePosition;
            this.isSpatial = true;
        }
    }
    
    // 存储跟踪的物体（objectId -> bbox）
    private java.util.Map<String, AnnotationData.BoundingBox> trackedObjects = new java.util.HashMap<>();
    
    public AnnotationOverlayView(Context context) {
        super(context);
        init();
    }
    
    public AnnotationOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }
    
    public AnnotationOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }
    
    private void init() {
        paint = new Paint();
        paint.setAntiAlias(true);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        
        annotations = new ArrayList<>();
        
        // 设置为透明背景
        setBackgroundColor(Color.TRANSPARENT);
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        // 绘制跟踪框（只显示矩形标注的跟踪框，箭头标注不显示）
        for (java.util.Map.Entry<String, AnnotationData.BoundingBox> entry : trackedObjects.entrySet()) {
            String objectId = entry.getKey();
            AnnotationData.BoundingBox bbox = entry.getValue();
            
            // 检查是否有对应的空间定位标注，如果是箭头类型则不绘制跟踪框
            boolean hasArrowAnnotation = false;
            for (Annotation annotation : annotations) {
                if (annotation.isSpatial && annotation.objectId != null && 
                    annotation.objectId.equals(objectId) && 
                    "arrow".equals(annotation.toolType)) {
                    hasArrowAnnotation = true;
                    break;
                }
            }
            
            // 只有矩形标注或没有对应标注时才绘制跟踪框
            if (!hasArrowAnnotation) {
                drawTrackingBox(canvas, bbox);
            }
        }
        
        // 绘制所有标注
        for (Annotation annotation : annotations) {
            drawAnnotation(canvas, annotation);
        }
    }
    
    private void drawAnnotation(Canvas canvas, Annotation annotation) {
        if (annotation.points == null || annotation.points.isEmpty()) {
            return;
        }
        
        paint.setColor(annotation.color);
        paint.setStrokeWidth(annotation.strokeWidth);
        
        int width = getWidth();
        int height = getHeight();
        
        // 将归一化坐标转换为像素坐标
        List<PointF> pixelPoints = new ArrayList<>();
        for (AnnotationData.AnnotationPoint point : annotation.points) {
            pixelPoints.add(new PointF(
                (float) (point.getX() * width),
                (float) (point.getY() * height)
            ));
        }
        
        switch (annotation.toolType) {
            case "pen":
                drawPath(canvas, pixelPoints);
                break;
            case "rectangle":
                drawRectangle(canvas, pixelPoints);
                break;
            case "arrow":
                drawArrow(canvas, pixelPoints);
                break;
            case "text":
                drawText(canvas, pixelPoints, annotation.text, annotation.fontSize);
                break;
            case "object-track":
                // 物体跟踪标注，通常显示为文字
                if (annotation.text != null && !annotation.text.isEmpty()) {
                    drawText(canvas, pixelPoints, annotation.text, annotation.fontSize);
                }
                break;
        }
    }
    
    /**
     * 绘制跟踪框
     */
    private void drawTrackingBox(Canvas canvas, AnnotationData.BoundingBox bbox) {
        if (bbox == null) return;
        
        int width = getWidth();
        int height = getHeight();
        
        float x = (float) (bbox.getX() * width);
        float y = (float) (bbox.getY() * height);
        float w = (float) (bbox.getWidth() * width);
        float h = (float) (bbox.getHeight() * height);
        
        Paint boxPaint = new Paint(paint);
        boxPaint.setColor(Color.GREEN);
        boxPaint.setStrokeWidth(3f);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setPathEffect(new android.graphics.DashPathEffect(new float[]{10, 5}, 0));
        
        canvas.drawRect(x, y, x + w, y + h, boxPaint);
    }
    
    private void drawPath(Canvas canvas, List<PointF> points) {
        if (points.size() < 2) return;
        
        Path path = new Path();
        path.moveTo(points.get(0).x, points.get(0).y);
        
        for (int i = 1; i < points.size(); i++) {
            path.lineTo(points.get(i).x, points.get(i).y);
        }
        
        canvas.drawPath(path, paint);
    }
    
    private void drawRectangle(Canvas canvas, List<PointF> points) {
        if (points.size() < 2) return;
        
        PointF start = points.get(0);
        PointF end = points.get(1);
        
        canvas.drawRect(start.x, start.y, end.x, end.y, paint);
    }
    
    private void drawArrow(Canvas canvas, List<PointF> points) {
        if (points.size() < 2) return;
        
        PointF start = points.get(0);
        PointF end = points.get(1);
        
        // 绘制线段
        canvas.drawLine(start.x, start.y, end.x, end.y, paint);
        
        // 绘制箭头
        float angle = (float) Math.atan2(end.y - start.y, end.x - start.x);
        float arrowSize = 30f;
        
        Path arrowPath = new Path();
        arrowPath.moveTo(end.x, end.y);
        arrowPath.lineTo(
            end.x - arrowSize * (float) Math.cos(angle - Math.PI / 6),
            end.y - arrowSize * (float) Math.sin(angle - Math.PI / 6)
        );
        arrowPath.moveTo(end.x, end.y);
        arrowPath.lineTo(
            end.x - arrowSize * (float) Math.cos(angle + Math.PI / 6),
            end.y - arrowSize * (float) Math.sin(angle + Math.PI / 6)
        );
        
        canvas.drawPath(arrowPath, paint);
    }
    
    private void drawText(Canvas canvas, List<PointF> points, String text, float fontSize) {
        if (points.isEmpty() || text == null) return;
        
        PointF point = points.get(0);
        
        Paint textPaint = new Paint(paint);
        textPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(fontSize);
        
        canvas.drawText(text, point.x, point.y, textPaint);
    }
    
    /**
     * 接收并绘制标注数据（从Map）
     */
    public void addAnnotation(java.util.Map<String, Object> data) {
        if (data == null) {
            Log.e(TAG, "❌ addAnnotation: data为null");
            return;
        }
        
        Log.d(TAG, "========================================");
        Log.d(TAG, "=== AnnotationOverlayView.addAnnotation ===");
        Log.d(TAG, "========================================");
        Log.d(TAG, "收到标注数据Map，键数量: " + data.size());
        
        try {
            // 从Map创建AnnotationData
            AnnotationData annotationData = new AnnotationData();
            
            if (data.containsKey("action")) {
                String action = (String) data.get("action");
                annotationData.setAction(action);
                Log.d(TAG, "✅ action: " + action);
            } else {
                Log.w(TAG, "⚠️ 缺少action字段");
            }
            
            if (data.containsKey("toolType")) {
                String toolType = (String) data.get("toolType");
                annotationData.setToolType(toolType);
                Log.d(TAG, "✅ toolType: " + toolType);
            }
            
            if (data.containsKey("color")) {
                String color = (String) data.get("color");
                annotationData.setColor(color);
                Log.d(TAG, "✅ color: " + color);
            }
            
            if (data.containsKey("strokeWidth")) {
                Object sw = data.get("strokeWidth");
                if (sw instanceof Number) {
                    int strokeWidth = ((Number) sw).intValue();
                    annotationData.setStrokeWidth(strokeWidth);
                    Log.d(TAG, "✅ strokeWidth: " + strokeWidth);
                }
            }
            
            if (data.containsKey("text")) {
                String text = (String) data.get("text");
                annotationData.setText(text);
                Log.d(TAG, "✅ text: " + text);
            }
            
            if (data.containsKey("fontSize")) {
                Object fs = data.get("fontSize");
                if (fs instanceof Number) {
                    int fontSize = ((Number) fs).intValue();
                    annotationData.setFontSize(fontSize);
                    Log.d(TAG, "✅ fontSize: " + fontSize);
                }
            }
            
            // 解析空间定位标注相关字段
            if (data.containsKey("objectId")) {
                String objectId = (String) data.get("objectId");
                annotationData.setObjectId(objectId);
                Log.d(TAG, "✅ objectId: " + objectId);
            }
            
            if (data.containsKey("bbox")) {
                Object bboxObj = data.get("bbox");
                if (bboxObj instanceof java.util.Map) {
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> bboxMap = (java.util.Map<String, Object>) bboxObj;
                    AnnotationData.BoundingBox bbox = new AnnotationData.BoundingBox();
                    
                    if (bboxMap.containsKey("x")) {
                        Object xObj = bboxMap.get("x");
                        if (xObj instanceof Number) {
                            bbox.setX(((Number) xObj).doubleValue());
                        }
                    }
                    if (bboxMap.containsKey("y")) {
                        Object yObj = bboxMap.get("y");
                        if (yObj instanceof Number) {
                            bbox.setY(((Number) yObj).doubleValue());
                        }
                    }
                    if (bboxMap.containsKey("width")) {
                        Object wObj = bboxMap.get("width");
                        if (wObj instanceof Number) {
                            bbox.setWidth(((Number) wObj).doubleValue());
                        }
                    }
                    if (bboxMap.containsKey("height")) {
                        Object hObj = bboxMap.get("height");
                        if (hObj instanceof Number) {
                            bbox.setHeight(((Number) hObj).doubleValue());
                        }
                    }
                    
                    annotationData.setBbox(bbox);
                    Log.d(TAG, "✅ bbox: (" + bbox.getX() + ", " + bbox.getY() + ", " + bbox.getWidth() + ", " + bbox.getHeight() + ")");
                }
            }
            
            if (data.containsKey("relativePosition")) {
                Object relPosObj = data.get("relativePosition");
                if (relPosObj instanceof java.util.Map) {
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> relPosMap = (java.util.Map<String, Object>) relPosObj;
                    double x = 0, y = 0;
                    
                    if (relPosMap.containsKey("x")) {
                        Object xObj = relPosMap.get("x");
                        if (xObj instanceof Number) {
                            x = ((Number) xObj).doubleValue();
                        }
                    }
                    if (relPosMap.containsKey("y")) {
                        Object yObj = relPosMap.get("y");
                        if (yObj instanceof Number) {
                            y = ((Number) yObj).doubleValue();
                        }
                    }
                    
                    annotationData.setRelativePosition(new AnnotationData.AnnotationPoint(x, y));
                    Log.d(TAG, "✅ relativePosition: (" + x + ", " + y + ")");
                }
            }
            
            // 解析points
            if (data.containsKey("points")) {
                Object pointsObj = data.get("points");
                Log.d(TAG, "points对象类型: " + (pointsObj != null ? pointsObj.getClass().getName() : "NULL"));
                
                if (pointsObj instanceof List) {
                    List<?> pointsList = (List<?>) pointsObj;
                    Log.d(TAG, "points列表大小: " + pointsList.size());
                    List<AnnotationData.AnnotationPoint> annotationPoints = new ArrayList<>();
                    
                    for (int i = 0; i < pointsList.size(); i++) {
                        Object pointObj = pointsList.get(i);
                        if (pointObj instanceof java.util.Map) {
                            java.util.Map<?, ?> pointMap = (java.util.Map<?, ?>) pointObj;
                            double x = 0, y = 0;
                            
                            if (pointMap.containsKey("x")) {
                                Object xObj = pointMap.get("x");
                                if (xObj instanceof Number) {
                                    x = ((Number) xObj).doubleValue();
                                }
                            }
                            if (pointMap.containsKey("y")) {
                                Object yObj = pointMap.get("y");
                                if (yObj instanceof Number) {
                                    y = ((Number) yObj).doubleValue();
                                }
                            }
                            
                            annotationPoints.add(new AnnotationData.AnnotationPoint(x, y));
                            if (i < 3) {  // 只打印前3个点
                                Log.d(TAG, "  点[" + i + "]: (" + x + ", " + y + ")");
                            }
                        }
                    }
                    
                    annotationData.setPoints(annotationPoints);
                    Log.d(TAG, "✅ 解析了 " + annotationPoints.size() + " 个点");
                } else {
                    Log.w(TAG, "⚠️ points不是List类型");
                }
            } else {
                Log.w(TAG, "⚠️ 缺少points字段");
            }
            
            Log.d(TAG, "调用receiveAnnotation()...");
            receiveAnnotation(annotationData);
            Log.d(TAG, "✅ receiveAnnotation()完成");
            
        } catch (Exception e) {
            Log.e(TAG, "❌ 解析标注数据失败", e);
            e.printStackTrace();
        }
    }
    
    /**
     * 接收并绘制标注数据
     */
    public void receiveAnnotation(AnnotationData data) {
        if (data == null) {
            Log.e(TAG, "❌ receiveAnnotation: data为null");
            return;
        }
        
        Log.d(TAG, "========================================");
        Log.d(TAG, "=== AnnotationOverlayView.receiveAnnotation ===");
        Log.d(TAG, "========================================");
        Log.d(TAG, "action: " + data.getAction());
        Log.d(TAG, "toolType: " + data.getToolType());
        Log.d(TAG, "color: " + data.getColor());
        Log.d(TAG, "points数量: " + (data.getPoints() != null ? data.getPoints().size() : 0));
        
        String action = data.getAction();
        if (action == null) {
            Log.e(TAG, "❌ action为null，无法处理");
            return;
        }
        
        if ("clear".equals(action)) {
            Log.d(TAG, "清空所有标注");
            annotations.clear();
            trackedObjects.clear();
        } else if ("undo".equals(action)) {
            Log.d(TAG, "撤销最后一个标注，当前标注数: " + annotations.size());
            if (!annotations.isEmpty()) {
                Annotation removed = annotations.remove(annotations.size() - 1);
                // 如果是空间定位标注，也移除跟踪对象
                if (removed.isSpatial && removed.objectId != null) {
                    trackedObjects.remove(removed.objectId);
                }
            }
        } else if ("bind-object".equals(action)) {
            // 绑定物体并添加空间定位标注
            Log.d(TAG, "绑定物体并添加空间定位标注");
            int color = parseColor(data.getColor());
            float strokeWidth = data.getStrokeWidth() != null ? data.getStrokeWidth().floatValue() : 4f;
            float fontSize = data.getFontSize() != null ? data.getFontSize().floatValue() : 12f;
            
            if (data.getObjectId() != null && data.getBbox() != null && data.getPoints() != null && !data.getPoints().isEmpty()) {
                // 存储跟踪对象
                trackedObjects.put(data.getObjectId(), data.getBbox());
                
                // 创建空间定位标注
                Annotation annotation = new Annotation(
                    data.getToolType() != null ? data.getToolType() : "object-track",
                    data.getPoints(),
                    color,
                    strokeWidth,
                    data.getText(),
                    fontSize,
                    data.getObjectId(),
                    data.getBbox(),
                    data.getRelativePosition()
                );
                
                annotations.add(annotation);
                Log.d(TAG, "✅ 空间定位标注已添加，objectId: " + data.getObjectId());
            } else {
                Log.w(TAG, "⚠️ 空间定位标注数据不完整");
            }
        } else if ("update-object".equals(action)) {
            // 更新物体位置
            Log.d(TAG, "更新物体位置");
            if (data.getObjectId() != null && data.getBbox() != null) {
                // 更新跟踪对象
                trackedObjects.put(data.getObjectId(), data.getBbox());
                
                // 更新所有绑定到此物体的标注位置
                for (Annotation annotation : annotations) {
                    if (annotation.isSpatial && annotation.objectId != null && annotation.objectId.equals(data.getObjectId())) {
                        annotation.bbox = data.getBbox();
                        
                        // 更新标注位置（基于工具类型）
                        if (annotation.bbox != null) {
                            if ("rectangle".equals(annotation.toolType)) {
                                // 矩形：更新两个点（左上角和右下角）
                                if (annotation.points.size() >= 2) {
                                    annotation.points.set(0, new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX(),
                                        annotation.bbox.getY()
                                    ));
                                    annotation.points.set(1, new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth(),
                                        annotation.bbox.getY() + annotation.bbox.getHeight()
                                    ));
                                } else {
                                    // 如果点数不够，重新创建
                                    annotation.points.clear();
                                    annotation.points.add(new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX(),
                                        annotation.bbox.getY()
                                    ));
                                    annotation.points.add(new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth(),
                                        annotation.bbox.getY() + annotation.bbox.getHeight()
                                    ));
                                }
                            } else if ("arrow".equals(annotation.toolType)) {
                                // 箭头：更新起点和终点
                                // 起点在物体中心，终点在物体中心向右下方
                                if (annotation.points.size() >= 2) {
                                    annotation.points.set(0, new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth() * 0.5,
                                        annotation.bbox.getY() + annotation.bbox.getHeight() * 0.5
                                    ));
                                    annotation.points.set(1, new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth() * 0.8,
                                        annotation.bbox.getY() + annotation.bbox.getHeight() * 0.8
                                    ));
                                } else {
                                    // 如果点数不够，重新创建
                                    annotation.points.clear();
                                    annotation.points.add(new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth() * 0.5,
                                        annotation.bbox.getY() + annotation.bbox.getHeight() * 0.5
                                    ));
                                    annotation.points.add(new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + annotation.bbox.getWidth() * 0.8,
                                        annotation.bbox.getY() + annotation.bbox.getHeight() * 0.8
                                    ));
                                }
                            } else {
                                // 其他类型（如text）：使用相对位置计算
                                if (annotation.relativePosition != null && !annotation.points.isEmpty()) {
                                    AnnotationData.AnnotationPoint relPos = annotation.relativePosition;
                                    AnnotationData.AnnotationPoint newPoint = new AnnotationData.AnnotationPoint(
                                        annotation.bbox.getX() + relPos.getX() * annotation.bbox.getWidth(),
                                        annotation.bbox.getY() + relPos.getY() * annotation.bbox.getHeight()
                                    );
                                    annotation.points.set(0, newPoint);
                                }
                            }
                        }
                    }
                }
                
                Log.d(TAG, "✅ 物体位置已更新，objectId: " + data.getObjectId());
                // 触发重绘以显示更新
                postInvalidate();
            } else {
                Log.w(TAG, "⚠️ 更新物体位置数据不完整");
            }
        } else if ("draw".equals(action)) {
            int color = parseColor(data.getColor());
            float strokeWidth = data.getStrokeWidth() != null ? data.getStrokeWidth().floatValue() : 4f;
            float fontSize = data.getFontSize() != null ? data.getFontSize().floatValue() : 12f;
            
            Log.d(TAG, "添加绘制标注:");
            Log.d(TAG, "  - toolType: " + data.getToolType());
            Log.d(TAG, "  - color: " + Integer.toHexString(color));
            Log.d(TAG, "  - strokeWidth: " + strokeWidth);
            Log.d(TAG, "  - points: " + (data.getPoints() != null ? data.getPoints().size() : 0));
            
            if (data.getPoints() == null || data.getPoints().isEmpty()) {
                Log.w(TAG, "⚠️ points为空，跳过绘制");
                return;
            }
            
            Annotation annotation = new Annotation(
                data.getToolType(),
                data.getPoints(),
                color,
                strokeWidth,
                data.getText(),
                fontSize
            );
            
            annotations.add(annotation);
            Log.d(TAG, "✅ 标注已添加到列表，当前标注数: " + annotations.size());
        } else {
            Log.w(TAG, "⚠️ 未知的action: " + action);
        }
        
        // 触发重绘
        Log.d(TAG, "触发重绘...");
        postInvalidate();
        Log.d(TAG, "✅ 重绘已触发");
    }
    
    /**
     * 清空所有标注
     */
    public void clear() {
        annotations.clear();
        postInvalidate();
    }
    
    /**
     * 解析颜色字符串
     */
    private int parseColor(String colorString) {
        if (colorString == null || colorString.isEmpty()) {
            return Color.RED;
        }
        
        try {
            return Color.parseColor(colorString);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Invalid color: " + colorString, e);
            return Color.RED;
        }
    }
}

