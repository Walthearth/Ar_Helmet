package com.example.eyeandroidproject.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.Random;

public class VoicePrintView extends View {
    private Paint wavePaint;
    private Paint centerLinePaint;
    private Random random;
    private Handler handler;
    private boolean isAnimating = false;
    
    // 声纹数据点
    private ArrayList<Float> amplitudes;
    private int maxDataPoints = 100;
    private float maxAmplitude = 1.0f;
    
    // 颜色渐变
    private int[] gradientColors = {
        Color.parseColor("#4CAF50"),
        Color.parseColor("#2196F3"),
        Color.parseColor("#9C27B0"),
        Color.parseColor("#FF9800")
    };

    public VoicePrintView(Context context) {
        super(context);
        init();
    }

    public VoicePrintView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        wavePaint.setStyle(Paint.Style.FILL);
        
        centerLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerLinePaint.setColor(Color.parseColor("#4CAF50"));
        centerLinePaint.setStrokeWidth(2f);
        centerLinePaint.setAlpha(100);
        
        random = new Random();
        handler = new Handler(Looper.getMainLooper());
        
        amplitudes = new ArrayList<>();
        // 初始化一些随机数据
        for (int i = 0; i < maxDataPoints; i++) {
            amplitudes.add(random.nextFloat() * maxAmplitude);
        }
    }

    public void startAnimation() {
        if (!isAnimating) {
            isAnimating = true;
            updateAnimation();
        }
    }

    public void stopAnimation() {
        isAnimating = false;
        handler.removeCallbacksAndMessages(null);
    }

    private void updateAnimation() {
        if (!isAnimating) return;
        
        // 移除第一个数据，添加新的随机数据
        amplitudes.remove(0);
        amplitudes.add(random.nextFloat() * maxAmplitude);
        
        invalidate();
        
        // 每30毫秒更新一次，模拟实时声纹
        handler.postDelayed(this::updateAnimation, 30);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        int width = getWidth();
        int height = getHeight();
        int centerY = height / 2;
        
        // 绘制中心线
        canvas.drawLine(0, centerY, width, centerY, centerLinePaint);
        
        // 计算每个数据点的宽度
        float pointWidth = (float) width / maxDataPoints;
        
        // 绘制声波纹
        for (int i = 0; i < amplitudes.size(); i++) {
            float amplitude = amplitudes.get(i);
            
            // 根据振幅计算波纹高度
            float waveHeight = amplitude * centerY * 0.8f;
            
            // 计算颜色（根据振幅变化）
            int colorIndex = (int) (amplitude * (gradientColors.length - 1));
            colorIndex = Math.min(colorIndex, gradientColors.length - 1);
            wavePaint.setColor(gradientColors[colorIndex]);
            
            // 绘制波纹柱
            float left = i * pointWidth;
            float top = centerY - waveHeight;
            float right = left + pointWidth * 0.8f; // 留一点间隙
            float bottom = centerY + waveHeight;
            
            // 添加一些随机波动，使效果更自然
            float randomFactor = 0.2f + random.nextFloat() * 0.3f;
            float adjustedHeight = waveHeight * randomFactor;
            
            canvas.drawRect(
                left,
                centerY - adjustedHeight,
                right,
                centerY + adjustedHeight,
                wavePaint
            );
            
            // 绘制对称的波纹
            wavePaint.setAlpha(150);
            canvas.drawRect(
                left,
                centerY - adjustedHeight * 0.5f,
                right,
                centerY + adjustedHeight * 0.5f,
                wavePaint
            );
        }
        
        // 绘制扫描线效果
        wavePaint.setColor(Color.WHITE);
        wavePaint.setAlpha(50);
        float scanX = (System.currentTimeMillis() % 2000) / 2000f * width;
        canvas.drawRect(scanX - 20, 0, scanX + 20, height, wavePaint);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopAnimation();
    }
    
    public void simulateVoiceInput(float amplitude) {
        if (amplitudes.size() > 0) {
            amplitudes.remove(amplitudes.size() - 1);
            amplitudes.add(amplitude * maxAmplitude);
        }
    }
}