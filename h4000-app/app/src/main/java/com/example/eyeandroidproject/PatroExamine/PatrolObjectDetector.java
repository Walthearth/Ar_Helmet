package com.example.eyeandroidproject.PatroExamine;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

final class PatrolObjectDetector implements AutoCloseable {
    private static final int SIZE = 640;
    private static final int PLANE = SIZE * SIZE;
    private static final float MIN_SCORE = .3f;
    private static final float IOU_THRESHOLD = .45f;
    private static final int MAX_DETECTIONS = 20;

    // The same COCO subset and names as the call page's aiWorker.ts.
    private static final String[] LABELS = new String[80];

    static {
        LABELS[0] = "人";
        LABELS[24] = "背包";
        LABELS[25] = "雨伞";
        LABELS[26] = "手提包";
        LABELS[39] = "水瓶";
        LABELS[40] = "玻璃杯";
        LABELS[41] = "杯子";
        LABELS[56] = "椅子";
        LABELS[60] = "桌子";
        LABELS[62] = "显示器";
        LABELS[63] = "笔记本电脑";
        LABELS[64] = "鼠标";
        LABELS[65] = "遥控器";
        LABELS[66] = "键盘";
        LABELS[67] = "手机";
        LABELS[73] = "书本";
        LABELS[74] = "时钟";
        LABELS[76] = "剪刀";
    }

    private final OrtEnvironment environment = OrtEnvironment.getEnvironment();
    private final OrtSession session;
    private final String input;
    private final Bitmap square = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
    private final Canvas canvas = new Canvas(square);
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final int[] pixels = new int[PLANE];
    private final float[] channels = new float[3 * PLANE];

    PatrolObjectDetector(AssetManager assets) throws IOException, OrtException {
        try (InputStream stream = assets.open("yolov8n-640.onnx");
             ByteArrayOutputStream model = new ByteArrayOutputStream();
             OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            byte[] block = new byte[32 * 1024];
            int read;
            while ((read = stream.read(block)) != -1) {
                model.write(block, 0, read);
            }
            options.setIntraOpNumThreads(2);
            session = environment.createSession(model.toByteArray(), options);
        } catch (IOException | OrtException | RuntimeException error) {
            square.recycle();
            throw error;
        }
        input = session.getInputNames().iterator().next();
    }

    List<Detection> detect(Bitmap frame) throws OrtException {
        int width = frame.getWidth();
        int height = frame.getHeight();
        float scale = Math.min((float) SIZE / width, (float) SIZE / height);
        float padX = (SIZE - width * scale) / 2;
        float padY = (SIZE - height * scale) / 2;
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(frame, null,
                new RectF(padX, padY, padX + width * scale, padY + height * scale), paint);
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE);
        for (int i = 0; i < PLANE; i++) {
            int color = pixels[i];
            channels[i] = Color.red(color) / 255f;
            channels[PLANE + i] = Color.green(color) / 255f;
            channels[2 * PLANE + i] = Color.blue(color) / 255f;
        }
        try (OnnxTensor tensor = OnnxTensor.createTensor(
                environment, FloatBuffer.wrap(channels), new long[]{1, 3, SIZE, SIZE});
             OrtSession.Result outputs = session.run(Collections.singletonMap(input, tensor))) {
            float[][] predictions = ((float[][][]) outputs.get(0).getValue())[0];
            return decode(predictions, width, height, scale, padX, padY);
        }
    }

    static List<Detection> decode(float[][] rows, int width, int height,
                                  float scale, float padX, float padY) {
        if (rows.length != 4 + LABELS.length) {
            throw new IllegalArgumentException("Unexpected YOLOv8n output shape");
        }
        List<Detection> candidates = new ArrayList<>();
        for (int index = 0; index < rows[0].length; index++) {
            int bestClass = -1;
            float score = 0f;
            for (int label = 0; label < LABELS.length; label++) {
                if (rows[label + 4][index] > score) {
                    score = rows[label + 4][index];
                    bestClass = label;
                }
            }
            if (score < MIN_SCORE || bestClass < 0 || LABELS[bestClass] == null) {
                continue;
            }
            float centerX = rows[0][index];
            float centerY = rows[1][index];
            float halfWidth = rows[2][index] / 2;
            float halfHeight = rows[3][index] / 2;
            float left = Math.max(0, (centerX - halfWidth - padX) / (scale * width));
            float top = Math.max(0, (centerY - halfHeight - padY) / (scale * height));
            float right = Math.min(1, (centerX + halfWidth - padX) / (scale * width));
            float bottom = Math.min(1, (centerY + halfHeight - padY) / (scale * height));
            if (right > left && bottom > top) {
                candidates.add(new Detection(bestClass, LABELS[bestClass], score, left, top, right, bottom));
            }
        }
        candidates.sort(Comparator.comparingDouble((Detection box) -> box.score).reversed());
        List<Detection> kept = new ArrayList<>();
        for (Detection candidate : candidates) {
            boolean duplicate = false;
            for (Detection previous : kept) {
                if (previous.classId == candidate.classId && candidate.iou(previous) > IOU_THRESHOLD) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                kept.add(candidate);
                if (kept.size() == MAX_DETECTIONS) {
                    break;
                }
            }
        }
        return kept;
    }

    @Override
    public void close() {
        try {
            session.close();
        } catch (OrtException error) {
            android.util.Log.w("PatrolRecognition", "Could not release inference session", error);
        } finally {
            square.recycle();
        }
    }

    static final class Detection {
        final int classId;
        final String label;
        final float score;
        final float left;
        final float top;
        final float right;
        final float bottom;

        Detection(int classId, String label, float score, float left, float top, float right, float bottom) {
            this.classId = classId;
            this.label = label;
            this.score = score;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }

        float iou(Detection other) {
            float overlapWidth = Math.max(0, Math.min(right, other.right) - Math.max(left, other.left));
            float overlapHeight = Math.max(0, Math.min(bottom, other.bottom) - Math.max(top, other.top));
            float intersection = overlapWidth * overlapHeight;
            float union = (right - left) * (bottom - top)
                    + (other.right - other.left) * (other.bottom - other.top) - intersection;
            return intersection / union;
        }
    }
}
