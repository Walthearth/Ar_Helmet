package com.example.eyeandroidproject.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 在相机画面上绘制 AR 路径与连续箭头（类似百度地图AR导航）
 * 箭头显示在路面上，根据距离调整大小和位置
 */
public class ArPathOverlayView extends View {

    private final Paint pathPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<PointF> normalizedPoints = Collections.emptyList();
    private List<Float> segmentDistances = new ArrayList<>(); // 每段的距离（米）
    private float totalDistance = 0f; // 总距离（米）
    private float density;

    public ArPathOverlayView(Context context) {
        super(context);
        init(context);
    }

    public ArPathOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ArPathOverlayView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        density = context.getResources().getDisplayMetrics().density;

        // 路径线（半透明青色）
        pathPaint.setColor(0xAA00BCD4);
        pathPaint.setStyle(Paint.Style.STROKE);
        pathPaint.setStrokeWidth(dp(4));
        pathPaint.setStrokeCap(Paint.Cap.ROUND);

        // 箭头填充（黄色，类似百度地图）
        arrowPaint.setColor(0xFFFFD54F);
        arrowPaint.setStyle(Paint.Style.FILL);

        // 箭头轮廓（深色，增强立体感）
        arrowOutlinePaint.setColor(0xFFF57F17);
        arrowOutlinePaint.setStyle(Paint.Style.STROKE);
        arrowOutlinePaint.setStrokeWidth(dp(2));

        pointPaint.setColor(0xFFFFFFFF);
        pointPaint.setStyle(Paint.Style.FILL);
    }

    public void setNormalizedPoints(List<PointF> points) {
        this.normalizedPoints = points != null ? points : new ArrayList<>();
        invalidate();
    }

    /**
     * 设置路径段距离信息（用于根据距离调整箭头大小）
     */
    public void setSegmentDistances(List<Float> distances, float totalDist) {
        this.segmentDistances = distances != null ? distances : new ArrayList<>();
        this.totalDistance = totalDist;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (normalizedPoints.size() < 2) return;

        // 将路径点投影到屏幕坐标（路面区域）
        List<PointF> projected = projectPointsToRoad();

        // 绘制路径线
        Path path = new Path();
        path.moveTo(projected.get(0).x, projected.get(0).y);
        for (int i = 1; i < projected.size(); i++) {
            path.lineTo(projected.get(i).x, projected.get(i).y);
        }
        canvas.drawPath(path, pathPaint);

        // 绘制路面上的AR导航箭头
        drawRoadArrows(canvas, projected);
    }

    /**
     * 将路径点投影到路面区域（屏幕下半部分）
     * 根据距离调整位置：距离越远，箭头越靠近屏幕上方
     */
    private List<PointF> projectPointsToRoad() {
        List<PointF> output = new ArrayList<>(normalizedPoints.size());
        float screenWidth = getWidth();
        float screenHeight = getHeight();
        
        // 路面区域：屏幕下半部分（从40%到90%）
        float roadTop = screenHeight * 0.4f;
        float roadBottom = screenHeight * 0.9f;
        float roadHeight = roadBottom - roadTop;
        float roadCenterX = screenWidth * 0.5f;
        
        // 计算累计距离
        List<Float> cumulativeDistances = new ArrayList<>();
        float cumulative = 0f;
        cumulativeDistances.add(0f);
        for (int i = 0; i < segmentDistances.size(); i++) {
            cumulative += segmentDistances.get(i);
            cumulativeDistances.add(cumulative);
        }
        
        // 投影每个点到路面
        for (int i = 0; i < normalizedPoints.size(); i++) {
            PointF normalized = normalizedPoints.get(i);
            float distanceRatio = totalDistance > 0 ? cumulativeDistances.get(i) / totalDistance : 0f;
            
            // X坐标：根据归一化X坐标映射到屏幕宽度
            float x = normalized.x * screenWidth;
            
            // Y坐标：根据距离比例映射到路面区域（距离越远，Y越小，越靠上）
            // 使用非线性映射，使远处的点更集中
            float distanceFactor = 1f - (float) Math.pow(distanceRatio, 0.6f);
            float y = roadTop + distanceFactor * roadHeight;
            
            output.add(new PointF(x, y));
        }
        
        return output;
    }

    /**
     * 在路面上绘制AR导航箭头（类似百度地图）
     * 箭头大小根据距离调整，距离越远箭头越小
     */
    private void drawRoadArrows(Canvas canvas, List<PointF> points) {
        if (points.size() < 2) return;

        // 计算每段的屏幕长度和实际距离
        List<Float> segmentScreenLengths = new ArrayList<>();
        float totalScreenLength = 0f;
        for (int i = 0; i < points.size() - 1; i++) {
            float dx = points.get(i + 1).x - points.get(i).x;
            float dy = points.get(i + 1).y - points.get(i).y;
            float length = (float) Math.sqrt(dx * dx + dy * dy);
            segmentScreenLengths.add(length);
            totalScreenLength += length;
        }
        if (totalScreenLength == 0) return;

        // 计算累计距离（用于确定箭头大小）
        List<Float> cumulativeDistances = new ArrayList<>();
        float cumulative = 0f;
        cumulativeDistances.add(0f);
        for (int i = 0; i < segmentDistances.size(); i++) {
            cumulative += segmentDistances.get(i);
            cumulativeDistances.add(cumulative);
        }

        // 箭头间距（根据屏幕大小自适应）
        float baseSpacing = dp(80);
        float minArrowSize = dp(20);
        float maxArrowSize = dp(40);

        float nextArrowDistance = baseSpacing / 2f;
        float traveled = 0f;
        
        for (int i = 0; i < segmentScreenLengths.size(); i++) {
            float segmentLength = segmentScreenLengths.get(i);
            PointF start = points.get(i);
            PointF end = points.get(i + 1);
            float dx = end.x - start.x;
            float dy = end.y - start.y;

            while (nextArrowDistance <= traveled + segmentLength) {
                float distanceOnSegment = nextArrowDistance - traveled;
                float ratio = distanceOnSegment / segmentLength;
                float arrowX = start.x + ratio * dx;
                float arrowY = start.y + ratio * dy;
                
                // 计算当前箭头位置对应的实际距离
                float currentDistance = cumulativeDistances.get(i) + 
                    (cumulativeDistances.get(i + 1) - cumulativeDistances.get(i)) * ratio;
                
                // 根据距离调整箭头大小（距离越远，箭头越小）
                float distanceRatio = totalDistance > 0 ? currentDistance / totalDistance : 0f;
                float sizeFactor = 1f - distanceRatio * 0.5f; // 最远时缩小到50%
                float arrowLength = minArrowSize + (maxArrowSize - minArrowSize) * sizeFactor;
                float arrowWidth = arrowLength * 0.5f;
                
                // 计算箭头方向（基于坐标轴：上北下南左西右东）
                float normalizedDx = end.x - start.x;
                float normalizedDy = end.y - start.y;
                // 使用 atan2(dx, -dy) 使0度对应正北方
                float angle = (float) Math.toDegrees(Math.atan2(normalizedDx, -normalizedDy));
                
                drawRoadArrow(canvas, arrowX, arrowY, angle, arrowLength, arrowWidth, distanceRatio);
                nextArrowDistance += baseSpacing * (0.8f + distanceRatio * 0.4f); // 距离越远，间距稍大
            }
            traveled += segmentLength;
        }
    }

    /**
     * 绘制单个路面箭头（带阴影和轮廓，增强立体感）
     */
    private void drawRoadArrow(Canvas canvas, float cx, float cy, float angle, 
                               float length, float width, float distanceRatio) {
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(angle);

        // 根据距离调整透明度（距离越远，越透明）
        int alpha = (int) (255 * (1f - distanceRatio * 0.3f));
        arrowPaint.setAlpha(alpha);
        arrowOutlinePaint.setAlpha(alpha);

        // 绘制阴影（增强立体感）
        canvas.save();
        canvas.translate(dp(2), dp(2));
        Path shadowPath = createArrowPath(0, 0, length, width);
        Paint shadowPaint = new Paint(arrowPaint);
        shadowPaint.setColor(0x33000000);
        shadowPaint.setAlpha(alpha / 3);
        canvas.drawPath(shadowPath, shadowPaint);
        canvas.restore();

        // 绘制箭头主体
        Path arrowPath = createArrowPath(0, 0, length, width);
        canvas.drawPath(arrowPath, arrowPaint);
        canvas.drawPath(arrowPath, arrowOutlinePaint);

        canvas.restore();
    }

    /**
     * 创建箭头路径
     */
    private Path createArrowPath(float cx, float cy, float length, float width) {
        Path path = new Path();
        float halfWidth = width / 2f;
        // 箭头指向上方（对应北方）
        path.moveTo(cx, cy - length / 2f); // 箭头顶点
        path.lineTo(cx + halfWidth, cy + length / 2f); // 右下
        path.lineTo(cx + width * 0.3f, cy + length * 0.3f); // 中间右
        path.lineTo(cx, cy + length * 0.1f); // 中心
        path.lineTo(cx - width * 0.3f, cy + length * 0.3f); // 中间左
        path.lineTo(cx - halfWidth, cy + length / 2f); // 左下
        path.close();
        return path;
    }

    private float dp(float value) {
        return value * density;
    }
}


