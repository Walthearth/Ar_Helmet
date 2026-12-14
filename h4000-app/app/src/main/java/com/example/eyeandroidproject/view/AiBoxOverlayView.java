package com.example.eyeandroidproject.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import java.util.Collections;
import java.util.List;

/**
 * AI 识别框叠加层（第一期：固定样式，只画框 + 中文类别）
 *
 * 与 AnnotationOverlayView（人工标注）完全独立：
 * 不参与信令协商、不写回任何状态，仅消费 Web 端下发的 ai_detection 结果。
 * 无数据时不绘制任何内容，视觉效果与未接入前完全一致。
 */
public class AiBoxOverlayView extends View {

    private static final int BOX_COLOR = 0xFF00E5FF;

    /** 单条检测结果（坐标为归一化值，原点左上角） */
    public static class AiObject {
        public final int clsId;
        public final String name;
        public final float conf;
        public final float x;
        public final float y;
        public final float w;
        public final float h;

        public AiObject(int clsId, String name, float conf, float x, float y, float w, float h) {
            this.clsId = clsId;
            this.name = name;
            this.conf = conf;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    private final Paint boxPaint = new Paint();
    private final Paint labelBgPaint = new Paint();
    private final Paint labelTextPaint = new Paint();

    // 只在主线程读写
    private List<AiObject> objects = Collections.emptyList();
    private float frameW = 0f;
    private float frameH = 0f;
    private long lastSeq = -1;

    public AiBoxOverlayView(Context context) {
        super(context);
        init();
    }

    public AiBoxOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AiBoxOverlayView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;

        boxPaint.setAntiAlias(true);
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(2.5f * density);
        boxPaint.setColor(BOX_COLOR);

        labelBgPaint.setAntiAlias(true);
        labelBgPaint.setStyle(Paint.Style.FILL);
        labelBgPaint.setColor(0xB3000000);

        labelTextPaint.setAntiAlias(true);
        labelTextPaint.setStyle(Paint.Style.FILL);
        labelTextPaint.setColor(BOX_COLOR);
        labelTextPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 13f, getResources().getDisplayMetrics()));

        setBackgroundColor(Color.TRANSPARENT);
    }

    /**
     * 用最新一帧结果替换当前列表（主线程调用）。
     *
     * @return true 表示已接受并需要重绘；false 表示过期帧被丢弃
     */
    public boolean update(long seq, float frameWidth, float frameHeight, List<AiObject> list) {
        if (seq <= lastSeq) {
            return false;
        }
        lastSeq = seq;
        if (frameWidth > 0 && frameHeight > 0) {
            frameW = frameWidth;
            frameH = frameHeight;
        }
        objects = list != null ? list : Collections.<AiObject>emptyList();
        postInvalidate();
        return true;
    }

    /** 清空叠加层（挂断 / 暂停 / 长时无数据） */
    public void clear() {
        lastSeq = -1;
        objects = Collections.emptyList();
        frameW = 0f;
        frameH = 0f;
        postInvalidate();
    }

    public boolean isEmpty() {
        return objects.isEmpty();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (objects.isEmpty() || frameW <= 0f || frameH <= 0f) {
            return;
        }

        // SurfaceViewRenderer 默认按 SCALE_ASPECT_FILL 铺满：等比放大并居中裁切
        // 当画面与控件宽高比一致（当前固定 16:9）时，该映射退化为整屏线性映射
        float viewW = getWidth();
        float viewH = getHeight();
        float scale = Math.max(viewW / frameW, viewH / frameH);
        float drawW = frameW * scale;
        float drawH = frameH * scale;
        float offsetX = (viewW - drawW) / 2f;
        float offsetY = (viewH - drawH) / 2f;

        for (AiObject obj : objects) {
            float left = offsetX + obj.x * drawW;
            float top = offsetY + obj.y * drawH;
            float right = left + obj.w * drawW;
            float bottom = top + obj.h * drawH;
            if (right <= left || bottom <= top) {
                continue;
            }

            canvas.drawRect(left, top, right, bottom, boxPaint);

            if (obj.name == null || obj.name.isEmpty()) {
                continue;
            }
            float textWidth = labelTextPaint.measureText(obj.name);
            float textHeight = labelTextPaint.getTextSize();
            float padH = textHeight * 0.28f;
            float padV = textHeight * 0.18f;
            float labelW = textWidth + padH * 2f;
            float labelH = textHeight + padV * 2f;

            // 优先画在框上方，空间不足则画在框内顶部
            float labelTop = top - labelH >= 0 ? top - labelH : top;
            RectF bg = new RectF(left, labelTop, left + labelW, labelTop + labelH);
            canvas.drawRect(bg, labelBgPaint);
            canvas.drawText(obj.name, left + padH, labelTop + padV + textHeight * 0.82f, labelTextPaint);
        }
    }
}
