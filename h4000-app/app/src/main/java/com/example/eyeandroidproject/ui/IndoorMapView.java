package com.example.eyeandroidproject.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.example.eyeandroidproject.model.IndoorPoi;
import com.example.eyeandroidproject.model.IndoorSegment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 简单的室内平面图，可展示节点、边以及高亮路径
 */
public class IndoorMapView extends View {

    private static final float NODE_RADIUS_DP = 8f;
    private static final float SELECTED_RADIUS_DP = 11f;

    private final Paint boundaryPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint segmentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint compassAxisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint compassTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint compassBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float density;

    private List<IndoorPoi> pois = Collections.emptyList();
    private List<IndoorSegment> segments = Collections.emptyList();
    private List<IndoorPoi> route = Collections.emptyList();
    private IndoorPoi selectedPoi;

    private OnPoiSelectedListener listener;

    public IndoorMapView(Context context) {
        super(context);
        init(context);
    }

    public IndoorMapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public IndoorMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    public IndoorMapView(Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init(context);
    }

    private void init(Context context) {
        density = context.getResources().getDisplayMetrics().density;

        boundaryPaint.setColor(0x33FFFFFF);
        boundaryPaint.setStyle(Paint.Style.STROKE);
        boundaryPaint.setStrokeWidth(dp(2));

        gridPaint.setColor(0x22FFFFFF);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(dp(1));

        segmentPaint.setColor(0x55FFFFFF);
        segmentPaint.setStrokeWidth(dp(3));
        segmentPaint.setStyle(Paint.Style.STROKE);
        segmentPaint.setStrokeCap(Paint.Cap.ROUND);

        routePaint.setColor(0xFF4FC3F7);
        routePaint.setStrokeWidth(dp(5));
        routePaint.setStyle(Paint.Style.STROKE);
        routePaint.setStrokeCap(Paint.Cap.ROUND);

        nodePaint.setStyle(Paint.Style.FILL);

        selectedPaint.setStyle(Paint.Style.FILL);
        selectedPaint.setColor(0xFFFF6D00);

        labelPaint.setColor(0xFFFFFFFF);
        labelPaint.setTextSize(dp(16)); // 从10dp增加到16dp，使文字更大更清晰
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setFakeBoldText(true); // 加粗文字，使其更醒目

        // 坐标轴画笔
        compassAxisPaint.setColor(0xFFFF6D00);
        compassAxisPaint.setStyle(Paint.Style.STROKE);
        compassAxisPaint.setStrokeWidth(dp(2.5f));
        compassAxisPaint.setStrokeCap(Paint.Cap.ROUND);

        // 坐标轴文字画笔
        compassTextPaint.setColor(0xFFFFFFFF);
        compassTextPaint.setTextSize(dp(18)); // 从12dp增加到18dp，使文字更大更清晰
        compassTextPaint.setTextAlign(Paint.Align.CENTER);
        compassTextPaint.setFakeBoldText(true);

        // 坐标轴背景画笔
        compassBgPaint.setColor(0xCC000000);
        compassBgPaint.setStyle(Paint.Style.FILL);
    }

    public void setData(List<IndoorPoi> pois, List<IndoorSegment> segments) {
        this.pois = pois != null ? pois : Collections.emptyList();
        this.segments = segments != null ? segments : Collections.emptyList();
        invalidate();
    }

    public void setRoute(List<IndoorPoi> route) {
        this.route = route != null ? route : Collections.emptyList();
        invalidate();
    }

    public void setSelectedPoi(@Nullable IndoorPoi poi) {
        this.selectedPoi = poi;
        invalidate();
    }

    public void setOnPoiSelectedListener(OnPoiSelectedListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float padding = dp(16);
        float width = getWidth() - padding * 2;
        float height = getHeight() - padding * 2;

        // 绘制左上角方向坐标轴
        drawCompass(canvas, padding);

        // 绘制背景边界
        canvas.drawRoundRect(padding, padding, padding + width, padding + height, dp(12), dp(12), boundaryPaint);

        // 网格
        for (int i = 1; i < 4; i++) {
            float x = padding + width * i / 4f;
            canvas.drawLine(x, padding, x, padding + height, gridPaint);
            float y = padding + height * i / 4f;
            canvas.drawLine(padding, y, padding + width, y, gridPaint);
        }

        // 绘制普通连线
        for (IndoorSegment segment : segments) {
            IndoorPoi a = findPoi(segment.getStartId());
            IndoorPoi b = findPoi(segment.getEndId());
            if (a == null || b == null) continue;
            PointF pa = project(a, padding, width, height);
            PointF pb = project(b, padding, width, height);
            canvas.drawLine(pa.x, pa.y, pb.x, pb.y, segmentPaint);
        }

        // 绘制路径（高亮）
        if (route.size() > 1) {
            Path routePath = new Path();
            IndoorPoi first = route.get(0);
            PointF firstPoint = project(first, padding, width, height);
            routePath.moveTo(firstPoint.x, firstPoint.y);
            for (int i = 1; i < route.size(); i++) {
                PointF p = project(route.get(i), padding, width, height);
                routePath.lineTo(p.x, p.y);
            }
            canvas.drawPath(routePath, routePaint);
        }

        // 节点
        for (IndoorPoi poi : pois) {
            PointF point = project(poi, padding, width, height);
            boolean inRoute = routeContains(poi);
            if ("出口".equals(poi.getCategory())) {
                nodePaint.setColor(0xFF4CAF50);
            } else if ("入口".equals(poi.getCategory())) {
                nodePaint.setColor(0xFFFFB74D);
            } else {
                nodePaint.setColor(inRoute ? 0xFF81D4FA : 0xFFFFFFFF);
            }
            float radius = poi.equals(selectedPoi) ? dp(SELECTED_RADIUS_DP) : dp(NODE_RADIUS_DP);
            canvas.drawCircle(point.x, point.y, radius, poi.equals(selectedPoi) ? selectedPaint : nodePaint);
            // 增加文字与节点的间距，从dp(3)增加到dp(8)，避免文字被节点遮挡
            canvas.drawText(poi.getName(), point.x, point.y - radius - dp(8), labelPaint);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            IndoorPoi tapped = findPoiNear(event.getX(), event.getY());
            if (tapped != null) {
                selectedPoi = tapped;
                if (listener != null) {
                    listener.onPoiSelected(tapped);
                }
                invalidate();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    private IndoorPoi findPoi(String id) {
        for (IndoorPoi poi : pois) {
            if (poi.getId().equals(id)) return poi;
        }
        return null;
    }

    private boolean routeContains(IndoorPoi poi) {
        for (IndoorPoi routePoi : route) {
            if (routePoi.getId().equals(poi.getId())) return true;
        }
        return false;
    }

    private IndoorPoi findPoiNear(float x, float y) {
        float padding = dp(16);
        float width = getWidth() - padding * 2;
        float height = getHeight() - padding * 2;
        float maxDistance = dp(20);
        IndoorPoi closest = null;
        float minDist = Float.MAX_VALUE;
        for (IndoorPoi poi : pois) {
            PointF point = project(poi, padding, width, height);
            float dx = x - point.x;
            float dy = y - point.y;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (dist < maxDistance && dist < minDist) {
                minDist = dist;
                closest = poi;
            }
        }
        return closest;
    }

    private PointF project(IndoorPoi poi, float padding, float width, float height) {
        float x = padding + poi.getNormalizedX() * width;
        float y = padding + poi.getNormalizedY() * height;
        return new PointF(x, y);
    }

    /**
     * 在左上角绘制方向坐标轴（上北下南左西右东）
     */
    private void drawCompass(Canvas canvas, float padding) {
        float compassSize = dp(80); // 坐标轴整体大小
        float compassX = padding + dp(40); // 往右下移动：从20dp增加到40dp
        float compassY = padding + dp(60); // 再往下移：从40dp增加到60dp
        float axisLength = dp(50); // 坐标轴长度
        float arrowSize = dp(8); // 箭头大小
        float centerX = compassX;
        float centerY = compassY;

        // 绘制半透明背景圆
        canvas.drawCircle(centerX, centerY, compassSize / 2, compassBgPaint);

        // 绘制坐标轴线条（十字）
        // 南北轴（垂直）
        canvas.drawLine(centerX, centerY - axisLength / 2, centerX, centerY + axisLength / 2, compassAxisPaint);
        // 东西轴（水平）
        canvas.drawLine(centerX - axisLength / 2, centerY, centerX + axisLength / 2, centerY, compassAxisPaint);

        // 绘制箭头（北）
        Path northArrow = new Path();
        northArrow.moveTo(centerX, centerY - axisLength / 2);
        northArrow.lineTo(centerX - arrowSize / 2, centerY - axisLength / 2 + arrowSize);
        northArrow.lineTo(centerX + arrowSize / 2, centerY - axisLength / 2 + arrowSize);
        northArrow.close();
        compassAxisPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(northArrow, compassAxisPaint);
        compassAxisPaint.setStyle(Paint.Style.STROKE);

        // 绘制箭头（南）
        Path southArrow = new Path();
        southArrow.moveTo(centerX, centerY + axisLength / 2);
        southArrow.lineTo(centerX - arrowSize / 2, centerY + axisLength / 2 - arrowSize);
        southArrow.lineTo(centerX + arrowSize / 2, centerY + axisLength / 2 - arrowSize);
        southArrow.close();
        compassAxisPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(southArrow, compassAxisPaint);
        compassAxisPaint.setStyle(Paint.Style.STROKE);

        // 绘制箭头（东）
        Path eastArrow = new Path();
        eastArrow.moveTo(centerX + axisLength / 2, centerY);
        eastArrow.lineTo(centerX + axisLength / 2 - arrowSize, centerY - arrowSize / 2);
        eastArrow.lineTo(centerX + axisLength / 2 - arrowSize, centerY + arrowSize / 2);
        eastArrow.close();
        compassAxisPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(eastArrow, compassAxisPaint);
        compassAxisPaint.setStyle(Paint.Style.STROKE);

        // 绘制箭头（西）
        Path westArrow = new Path();
        westArrow.moveTo(centerX - axisLength / 2, centerY);
        westArrow.lineTo(centerX - axisLength / 2 + arrowSize, centerY - arrowSize / 2);
        westArrow.lineTo(centerX - axisLength / 2 + arrowSize, centerY + arrowSize / 2);
        westArrow.close();
        compassAxisPaint.setStyle(Paint.Style.FILL);
        canvas.drawPath(westArrow, compassAxisPaint);
        compassAxisPaint.setStyle(Paint.Style.STROKE);

        // 绘制方向文字标注
        float textOffset = dp(18); // 文字距离中心的距离
        // 北
        canvas.drawText("北", centerX, centerY - axisLength / 2 - textOffset, compassTextPaint);
        // 南
        canvas.drawText("南", centerX, centerY + axisLength / 2 + textOffset, compassTextPaint);
        // 东
        canvas.drawText("东", centerX + axisLength / 2 + textOffset, centerY + dp(4), compassTextPaint);
        // 西
        canvas.drawText("西", centerX - axisLength / 2 - textOffset, centerY + dp(4), compassTextPaint);
    }

    private float dp(float value) {
        return value * density;
    }

    public interface OnPoiSelectedListener {
        void onPoiSelected(IndoorPoi poi);
    }
}


