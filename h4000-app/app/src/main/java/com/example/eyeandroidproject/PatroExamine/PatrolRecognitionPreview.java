package com.example.eyeandroidproject.PatroExamine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;

import androidx.camera.view.PreviewView;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class PatrolRecognitionPreview {
    private static final long SAMPLE_INTERVAL_MS = 750;
    private static final long BOX_EXPIRY_MS = 2000;
    private static final String TAG = "PatrolRecognition";

    private final PreviewView preview;
    private final Overlay overlay;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService inference = Executors.newSingleThreadExecutor();
    private final Runnable poll = this::sample;
    // Read and written only by the inference worker.
    private PatrolObjectDetector detector;
    private boolean enabled;
    private boolean busy;
    private int generation;
    private long lastFrame;

    PatrolRecognitionPreview(PreviewView preview) {
        this.preview = preview;
        overlay = new Overlay(preview.getContext());
        FrameLayout container = (FrameLayout) preview.getParent();
        container.addView(overlay, container.indexOfChild(preview) + 1,
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
        overlay.setVisibility(View.GONE);
    }

    void start() {
        if (enabled) {
            return;
        }
        enabled = true;
        lastFrame = 0;
        overlay.setVisibility(View.VISIBLE);
        overlay.show(Collections.emptyList(), "正在启动识别…");
        main.post(poll);
    }

    void stop() {
        if (!enabled) {
            return;
        }
        enabled = false;
        generation++;
        main.removeCallbacks(poll);
        overlay.show(Collections.emptyList(), "");
        overlay.setVisibility(View.GONE);
        inference.execute(() -> {
            if (detector != null) {
                detector.close();
                detector = null;
            }
        });
    }

    void close() {
        stop();
        inference.shutdown();
    }

    private void sample() {
        if (!enabled) {
            return;
        }
        main.postDelayed(poll, SAMPLE_INTERVAL_MS);
        long now = SystemClock.elapsedRealtime();
        if (lastFrame != 0 && now - lastFrame > BOX_EXPIRY_MS) {
            lastFrame = 0;
            overlay.show(Collections.emptyList(), "正在识别…");
        }
        if (busy || preview.getPreviewStreamState().getValue() != PreviewView.StreamState.STREAMING) {
            return;
        }
        // A bitmap of the displayed preview already includes its rotation and crop.
        Bitmap frame = preview.getBitmap();
        if (frame == null) {
            return;
        }
        busy = true;
        int requestGeneration = generation;
        inference.execute(() -> detect(frame, requestGeneration, now));
    }

    private void detect(Bitmap frame, int requestGeneration, long capturedAt) {
        try {
            if (detector == null) {
                detector = new PatrolObjectDetector(preview.getContext().getApplicationContext().getAssets());
            }
            List<PatrolObjectDetector.Detection> boxes = detector.detect(frame);
            main.post(() -> {
                busy = false;
                if (enabled && requestGeneration == generation
                        && SystemClock.elapsedRealtime() - capturedAt <= BOX_EXPIRY_MS) {
                    lastFrame = SystemClock.elapsedRealtime();
                    overlay.show(boxes, boxes.isEmpty() ? "未识别到目标" : "已识别 " + boxes.size() + " 项");
                }
            });
        } catch (Exception | LinkageError error) {
            Log.w(TAG, "Inference unavailable", error);
            main.post(() -> {
                busy = false;
                if (enabled && requestGeneration == generation) {
                    main.removeCallbacks(poll);
                    overlay.show(Collections.emptyList(), "图像识别暂不可用");
                }
            });
        } finally {
            frame.recycle();
        }
    }

    private static final class Overlay extends View {
        private final float density = getResources().getDisplayMetrics().density;
        private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
        private List<PatrolObjectDetector.Detection> boxes = Collections.emptyList();
        private String status = "";

        Overlay(Context context) {
            super(context);
            outline.setColor(Color.rgb(34, 224, 160));
            outline.setStyle(Paint.Style.STROKE);
            outline.setStrokeWidth(3 * density);
            background.setColor(0xe61b654d);
            text.setColor(Color.WHITE);
            text.setTextSize(20 * getResources().getDisplayMetrics().scaledDensity);
            text.setFakeBoldText(true);
        }

        void show(List<PatrolObjectDetector.Detection> results, String message) {
            boxes = results;
            if (!status.equals(message)) {
                status = message;
                setContentDescription(message);
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            for (PatrolObjectDetector.Detection box : boxes) {
                float left = box.left * getWidth();
                float top = box.top * getHeight();
                canvas.drawRect(left, top, box.right * getWidth(), box.bottom * getHeight(), outline);
                String label = box.label + " " + Math.round(100 * box.score) + "%";
                drawLabel(canvas, label, left, top - 2 * density - text.getFontSpacing());
            }
            if (!status.isEmpty()) {
                drawLabel(canvas, status, 12 * density, 12 * density);
            }
        }

        private void drawLabel(Canvas canvas, String label, float x, float y) {
            float inset = 5 * density;
            float width = text.measureText(label) + inset * 2;
            float height = text.getFontSpacing() + inset * 2;
            float left = Math.max(0, Math.min(x, getWidth() - width));
            float top = Math.max(0, Math.min(y, getHeight() - height));
            canvas.drawRoundRect(left, top, left + width, top + height,
                    5 * density, 5 * density, background);
            canvas.drawText(label, left + inset, top + inset - text.ascent(), text);
        }
    }
}
