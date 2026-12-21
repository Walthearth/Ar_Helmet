package com.example.eyeandroidproject.component;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import com.example.eyeandroidproject.R;
import com.example.eyeandroidproject.view.VoicePrintView;

import java.util.Random;

public class VoicePrintDialog extends Dialog {
    private VoicePrintView voicePrintView;
    private OnDialogButtonClickListener listener;
    private Random random;
    private Context context;

    private TextView recognitionStateText;
    private TextView recognitionText;
    //保存识别的最终结果
    private String recognitionResult;

    private Button btnConfirm;
    private Button btnCancel;

    private boolean isSimulating = false;
    private Handler handler;
    private final Runnable voiceSimulationRunnable = new Runnable() {
        @Override
        public void run() {
            if (isSimulating && voicePrintView != null) {
                // 模拟随机声纹输入
                float amplitude = 0.3f + random.nextFloat() * 0.7f;
                voicePrintView.simulateVoiceInput(amplitude);

                // 每100毫秒执行一次
                handler.postDelayed(this, 100);
            }
        }
    };

    //定义两个监听的按钮给外部调用的回调函数
    public interface OnDialogButtonClickListener {
        void onConfirmClicked(String msg);
        void onCancelClicked();
    }

    //给外部调用
    public VoicePrintDialog(Context context, OnDialogButtonClickListener listener) {
        super(context);
        this.context = context;
        this.listener = listener;
        this.random = new Random();
    }



    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_voice_print);
        init();
        startVoiceSimulation();
        recognitionStateText.setText("请说备注，停顿后说“完成备注”或“取消备注”");
        btnConfirm.setOnClickListener(v -> {
            if (listener != null) listener.onConfirmClicked(recognitionResult == null ? "" : recognitionResult);
            dismiss();
        });
        btnCancel.setOnClickListener(v -> {
            if (listener != null) listener.onCancelClicked();
            dismiss();
        });
    }

    // Share the inspection listener. Never open a second microphone or submit interim results.
    public void onSpeech(String text, String cmd) {
        if (!isShowing()) return;
        switch (cmd) {
            case "取消": case "取消备注": case "返回": btnCancel.performClick(); return;
            case "完成": case "完成备注": case "保存备注":
                if (recognitionResult != null && !recognitionResult.isEmpty()) btnConfirm.performClick();
                else recognitionStateText.setText("请先说出备注内容");
                return;
            default:
                recognitionResult = recognitionResult == null ? text : recognitionResult + "，" + text;
                recognitionText.setText(recognitionResult);
        }
    }

    private void init(){
        // 设置弹窗背景透明和宽度（页面初始化）
        if (getWindow() != null) {
            getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            // 获取屏幕宽度
            DisplayMetrics displayMetrics = new DisplayMetrics();
            WindowManager windowManager = (WindowManager) getContext().getSystemService(Context.WINDOW_SERVICE);
            if (windowManager != null) {
                windowManager.getDefaultDisplay().getMetrics(displayMetrics);
                int screenWidth = displayMetrics.widthPixels;

                // 设置Dialog宽度为屏幕宽度的85%
                WindowManager.LayoutParams params = getWindow().getAttributes();
                params.width = (int) (screenWidth * 0.40);
                params.height = WindowManager.LayoutParams.WRAP_CONTENT;
                getWindow().setAttributes(params);
            }
        }
        //控件变量初始化
        handler = new Handler(); // 添加这行
        recognitionText = findViewById(R.id.recognitionText);
        recognitionStateText = findViewById(R.id.recognitionState);
        voicePrintView = findViewById(R.id.voicePrintView);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnCancel = findViewById(R.id.btnCancel);

    }

    //开始声波模拟
    private void startVoiceSimulation() {
        if (!isSimulating) {
            isSimulating = true;
            handler.post(voiceSimulationRunnable);
        }
    }



    //停止波纹模拟
    private void stopVoiceSimulation() {
        // 停止模拟
        isSimulating = false;
        handler.removeCallbacks(voiceSimulationRunnable);
    }

    @Override public void dismiss() {
        stopVoiceSimulation();
        super.dismiss();
    }
}
