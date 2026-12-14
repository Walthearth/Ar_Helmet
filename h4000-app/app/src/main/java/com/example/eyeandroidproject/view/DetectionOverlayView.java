package com.example.eyeandroidproject.view;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * YOLO检测结果叠加层 —— 在PreviewView上绘制检测框和类别标签
 * 支持AR眼镜摄像头-显示屏偏移补偿
 */
public class DetectionOverlayView extends View {

    // === 检测框数据 ===
    private final List<DetectionBox> rawBoxes = new ArrayList<>();
    private final List<DetectionBox> smoothedBoxes = new ArrayList<>();
    private int missCount = 0;
    private static final int MAX_MISS = 3; // 连续3次（6秒）未检测到才消失
    private static final float EMA_ALPHA = 0.35f; // 平滑系数

    // === 偏移补偿 ===
    private float verticalOffsetPx = 0f;

    // === 模型输入尺寸（YOLO resize目标） ===
    private int modelInputWidth = 640;
    private int modelInputHeight = 640;

    // === 画笔 ===
    private final Paint boxPaintA;
    private final Paint boxPaintB;
    private final Paint boxPaintC;
    private final Paint labelBgPaint;
    private final Paint labelTextPaint;
    private final Paint focusPaint;

    private final float density;
    private final float strokeWidth;
    private final float labelTextSize;
    private final float cornerRadius;

    public DetectionOverlayView(Context context) {
        this(context, null);
    }

    public DetectionOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        strokeWidth = 4f * density;
        labelTextSize = 11f * density; // 适配小屏
        cornerRadius = 6f * density;

        // A型机柜 — 绿色
        boxPaintA = new Paint();
        boxPaintA.setColor(Color.parseColor("#00E676"));
        boxPaintA.setStyle(Paint.Style.STROKE);
        boxPaintA.setStrokeWidth(strokeWidth);
        boxPaintA.setAntiAlias(true);

        // B型机柜 — 蓝色
        boxPaintB = new Paint();
        boxPaintB.setColor(Color.parseColor("#448AFF"));
        boxPaintB.setStyle(Paint.Style.STROKE);
        boxPaintB.setStrokeWidth(strokeWidth);
        boxPaintB.setAntiAlias(true);

        // C型机柜 — 橙色
        boxPaintC = new Paint();
        boxPaintC.setColor(Color.parseColor("#FF9100"));
        boxPaintC.setStyle(Paint.Style.STROKE);
        boxPaintC.setStrokeWidth(strokeWidth);
        boxPaintC.setAntiAlias(true);

        // 标签背景
        labelBgPaint = new Paint();
        labelBgPaint.setStyle(Paint.Style.FILL);
        labelBgPaint.setAntiAlias(true);

        // 标签文字
        labelTextPaint = new Paint();
        labelTextPaint.setColor(Color.WHITE);
        labelTextPaint.setTextSize(labelTextSize);
        labelTextPaint.setAntiAlias(true);
        labelTextPaint.setFakeBoldText(true);

        // 焦点脉冲
        focusPaint = new Paint();
        focusPaint.setColor(Color.parseColor("#40FFFFFF"));
        focusPaint.setStyle(Paint.Style.FILL);
        focusPaint.setAntiAlias(true);

        // 从SharedPreferences读取用户偏移设置
        SharedPreferences prefs = context.getSharedPreferences("ar_settings", Context.MODE_PRIVATE);
        float offsetDp = prefs.getFloat("ar_offset_dp", 20f);
        verticalOffsetPx = offsetDp * density;
    }

    // === 公开方法 ===

    /**
     * 更新检测结果（从YOLO API回调中调用）
     * 
     * @param boxes 原始检测框列表（YOLO 640x640坐标系）
     */
    public void updateDetections(List<DetectionBox> boxes) {
        rawBoxes.clear();
        if (boxes != null) {
            rawBoxes.addAll(boxes);
        }

        if (rawBoxes.isEmpty()) {
            missCount++;
        } else {
            missCount = 0;
            smoothBoxes();
        }
        postInvalidate();
    }

    /**
     * 设置AR偏移量（dp值）
     */
    public void setVerticalOffsetDp(float offsetDp) {
        verticalOffsetPx = offsetDp * density;
        postInvalidate();
    }

    /**
     * 获取当前偏移量（dp）
     */
    public float getVerticalOffsetDp() {
        return verticalOffsetPx / density;
    }

    /**
     * 清除所有检测框
     */
    public void clear() {
        rawBoxes.clear();
        smoothedBoxes.clear();
        missCount = 0;
        postInvalidate();
    }

    // === 内部逻辑 ===

    /**
     * EMA平滑 + 匹配上一帧的框
     */
    private void smoothBoxes() {
        List<DetectionBox> newSmoothed = new ArrayList<>();

        for (DetectionBox raw : rawBoxes) {
            DetectionBox closest = findClosestMatch(raw);
            if (closest != null) {
                // EMA平滑
                closest.x = lerp(closest.x, raw.x, EMA_ALPHA);
                closest.y = lerp(closest.y, raw.y, EMA_ALPHA);
                closest.w = lerp(closest.w, raw.w, EMA_ALPHA);
                closest.h = lerp(closest.h, raw.h, EMA_ALPHA);
                closest.conf = raw.conf;
                closest.label = raw.label;
                newSmoothed.add(closest);
            } else {
                newSmoothed.add(new DetectionBox(raw));
            }
        }

        smoothedBoxes.clear();
        smoothedBoxes.addAll(newSmoothed);
    }

    /**
     * 在上一帧中找到与raw最接近的框（IoU匹配）
     */
    private DetectionBox findClosestMatch(DetectionBox raw) {
        DetectionBox best = null;
        float bestIoU = 0.3f; // IoU阈值
        for (DetectionBox prev : smoothedBoxes) {
            float iou = computeIoU(raw.toRect(), prev.toRect());
            if (iou > bestIoU) {
                bestIoU = iou;
                best = prev;
            }
        }
        return best;
    }

    private float computeIoU(RectF a, RectF b) {
        float ix = Math.max(a.left, b.left);
        float iy = Math.max(a.top, b.top);
        float iw = Math.min(a.right, b.right) - ix;
        float ih = Math.min(a.bottom, b.bottom) - iy;
        if (iw <= 0 || ih <= 0)
            return 0;

        float inter = iw * ih;
        float union = a.width() * a.height() + b.width() * b.height() - inter;
        return inter / union;
    }

    private float lerp(float from, float to, float alpha) {
        return from + (to - from) * alpha;
    }

    // === 调试 ===
    private static final boolean DEBUG = true; // 设为false关闭调试

    // === 绘制 ===

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // 调试：始终显示叠加层状态
        if (DEBUG) {
            Paint debugPaint = new Paint();
            debugPaint.setColor(Color.WHITE);
            debugPaint.setTextSize(10f * density); // 适配小屏
            debugPaint.setAntiAlias(true);
            debugPaint.setShadowLayer(4f, 1f, 1f, Color.BLACK);
            String info = String.format("OVERLAY | boxes:%d smooth:%d miss:%d/%d | offset:%.0fdp",
                    rawBoxes.size(), smoothedBoxes.size(), missCount, MAX_MISS, getVerticalOffsetDp());
            canvas.drawText(info, 10, 30, debugPaint);
        }

        if (missCount >= MAX_MISS || smoothedBoxes.isEmpty())
            return;

        int viewW = getWidth();
        int viewH = getHeight();
        if (viewW <= 0 || viewH <= 0)
            return;

        float scaleX = (float) viewW / modelInputWidth;
        float scaleY = (float) viewH / modelInputHeight;

        for (DetectionBox box : smoothedBoxes) {
            // YOLO坐标 → 屏幕坐标
            float left = box.x * scaleX;
            float top = box.y * scaleY + verticalOffsetPx; // AR偏移
            float right = (box.x + box.w) * scaleX;
            float bottom = (box.y + box.h) * scaleY + verticalOffsetPx;

            // 边界裁剪
            left = Math.max(0, Math.min(viewW, left));
            top = Math.max(0, Math.min(viewH, top));
            right = Math.max(0, Math.min(viewW, right));
            bottom = Math.max(0, Math.min(viewH, bottom));

            if (right - left < 10 || bottom - top < 10)
                continue;

            // 选择颜色
            Paint boxPaint;
            int labelBgColor;
            switch (box.label) {
                case "A":
                    boxPaint = boxPaintA;
                    labelBgColor = Color.parseColor("#CC00C853");
                    break;
                case "B":
                    boxPaint = boxPaintB;
                    labelBgColor = Color.parseColor("#CC2962FF");
                    break;
                case "C":
                    boxPaint = boxPaintC;
                    labelBgColor = Color.parseColor("#CCFF6D00");
                    break;
                default:
                    boxPaint = boxPaintA;
                    labelBgColor = Color.parseColor("#CC00C853");
            }

            // 半透明填充（弱化）
            focusPaint.setColor(boxPaint.getColor() & 0x20FFFFFF);
            canvas.drawRect(left, top, right, bottom, focusPaint);

            // 矩形边框
            canvas.drawRoundRect(left, top, right, bottom, cornerRadius, cornerRadius, boxPaint);

            // 四角加强
            float cornerLen = 20f * density;
            boxPaint.setStrokeWidth(strokeWidth * 1.5f);
            // 左上
            canvas.drawLine(left, top, left + cornerLen, top, boxPaint);
            canvas.drawLine(left, top, left, top + cornerLen, boxPaint);
            // 右上
            canvas.drawLine(right - cornerLen, top, right, top, boxPaint);
            canvas.drawLine(right, top, right, top + cornerLen, boxPaint);
            // 左下
            canvas.drawLine(left, bottom - cornerLen, left, bottom, boxPaint);
            canvas.drawLine(left, bottom, left + cornerLen, bottom, boxPaint);
            // 右下
            canvas.drawLine(right - cornerLen, bottom, right, bottom, boxPaint);
            canvas.drawLine(right, bottom - cornerLen, right, bottom, boxPaint);
            boxPaint.setStrokeWidth(strokeWidth);

            // 标签
            String labelText = box.label + "型机柜 " + (int) (box.conf * 100) + "%";
            float textWidth = labelTextPaint.measureText(labelText);
            float labelLeft = left;
            float labelTop = top - labelTextSize - 12f * density;
            if (labelTop < 0)
                labelTop = top + 4f * density; // 框太靠上，标签放里面

            labelBgPaint.setColor(labelBgColor);
            canvas.drawRoundRect(
                    labelLeft - 4f * density,
                    labelTop - 2f * density,
                    labelLeft + textWidth + 8f * density,
                    labelTop + labelTextSize + 6f * density,
                    4f * density, 4f * density,
                    labelBgPaint);
            canvas.drawText(labelText, labelLeft + 2f * density,
                    labelTop + labelTextSize, labelTextPaint);
        }
    }

    // === 检测框数据类 ===

    public static class DetectionBox {
        public float x, y, w, h; // 左上角坐标 + 宽高（YOLO坐标系）
        public String label; // 类别 A/B/C
        public float conf; // 置信度 0~1

        public DetectionBox() {
        }

        public DetectionBox(float x, float y, float w, float h, String label, float conf) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.conf = conf;
        }

        public DetectionBox(DetectionBox other) {
            this.x = other.x;
            this.y = other.y;
            this.w = other.w;
            this.h = other.h;
            this.label = other.label;
            this.conf = other.conf;
        }

        public RectF toRect() {
            return new RectF(x, y, x + w, y + h);
        }
    }
}
