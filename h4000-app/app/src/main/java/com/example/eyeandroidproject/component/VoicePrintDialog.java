package com.example.eyeandroidproject.component;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.baidu.speech.EventListener;
import com.baidu.speech.EventManager;
import com.baidu.speech.EventManagerFactory;
import com.baidu.speech.asr.SpeechConstant;
import com.example.eyeandroidproject.R;
import com.example.eyeandroidproject.constants.BuildVoiceConfig;
import com.example.eyeandroidproject.view.VoicePrintView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;
import java.util.Random;

public class VoicePrintDialog extends Dialog  implements EventListener {
    private VoicePrintView voicePrintView;
    private OnDialogButtonClickListener listener;
    private Random random;
    private Context context;

    //和语音识别相关
    private static final String TAG = "OnlineRecognition";
    private static final int REQUEST_CODE_AUDIO = 100;
    private EventManager asr;

    //和语音识别相关的控件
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
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_voice_print);
        //文字展示
        init();
        //检查并且获取麦克风和录音权限
        checkPermissions();
        // 模拟声纹输入
        startVoiceSimulation();
        //开始进行语音识别
        startRecognition();
        //点击确认按钮
        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    // 使用识别结果，如果没有识别结果则传空字符串
                    String resultToSend = recognitionResult != null ? recognitionResult : "";
                    listener.onConfirmClicked(resultToSend);
                }
                stopVoiceSimulation();
                dismiss();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onCancelClicked();
                }
                stopVoiceSimulation();
                dismiss();
            }
        });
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

        //注册声音识别监听（百度的语音识别sdk）
        asr = EventManagerFactory.create(context, "asr");
        // 2. 注册事件监听器
        asr.registerListener(this);
    }


    /**
     * 检查并申请录音权限
     */
    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Activity activity = (Activity) context;
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_CODE_AUDIO);
        }
    }

    //开始进行声音识别
    private void startRecognition() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(context, "请先授予录音权限", Toast.LENGTH_SHORT).show();
            return;
        }

        // 构建识别参数
        Map<String, Object> params = BuildVoiceConfig.getParam();
        // 在线识别基本参数
        // 显式启用新一代VAD
        params.put(SpeechConstant.VAD, "VAD_DNN");
        // 设置尾端点超时为10000毫秒（10秒）- 增加超时时间，避免停顿一下就结束识别
        params.put(SpeechConstant.VAD_ENDPOINT_TIMEOUT, 55000);
        // 关闭音量回调（你已关闭，保持即可）
        params.put(SpeechConstant.ACCEPT_AUDIO_VOLUME, false);
        try {
            String json = new JSONObject(params).toString();
            Log.d(TAG, "识别参数: " + json);
            // 发送开始识别事件
            asr.send(SpeechConstant.ASR_START, json, null, 0, 0);
            recognitionStateText.setText("正在识别...");
        } catch (Exception e) {
            Log.e(TAG, "启动识别失败", e);
            Toast.makeText(context, "启动识别失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 解析识别结果
     */
    private void parseRecognitionResult(String params) {
        if (params == null || params.isEmpty()) {
            return;
        }
        try {
            Activity activity = (Activity) context;
            JSONObject json = new JSONObject(params);
            // 最终识别结果
            if (json.has("result_type") && json.getString("result_type").equals("final_result")) {
                String result = json.optString("best_result", "");
                //将结果保存到全局变量
                this.recognitionResult = result;
                activity.runOnUiThread(() -> {
                    this.recognitionText.setText(result);
                    Log.d(TAG, "最终结果: " + result);
                });
            }
            // 临时识别结果（实时显示）
            else if (json.has("result_type") && json.getString("result_type").equals("partial_result")) {
                String result = json.optString("best_result", "");
                activity.runOnUiThread(() -> {
                    this.recognitionText.setText(result);
                    Log.d(TAG, "临时结果: " + result);
                });
            }
        } catch (JSONException e) {
            Log.e(TAG, "解析识别结果失败", e);
        }
    }


    //识别结果回调
    @Override
    public void onEvent(String name, String params, byte[] data, int offset, int length) {
        Log.d(TAG, "事件: " + name + ", 参数: " + params);
        Activity activity = (Activity) context;
        if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_PARTIAL)) {
            // 识别结果回调
            parseRecognitionResult(params);
        } else if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_READY)) {
            // 识别引擎就绪
            activity.runOnUiThread(() -> {
                recognitionStateText.setText("请开始说话...");
                Log.d(TAG, "识别引擎就绪");
            });
        } else if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_BEGIN)) {
            // 开始录音
            activity.runOnUiThread(() -> {
                recognitionStateText.setText("正在录音...");
                Log.d(TAG, "开始录音");
            });
        } else if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_END)) {
            // 录音结束
            activity.runOnUiThread(() -> {
                recognitionStateText.setText("录音结束，正在识别...");
                Log.d(TAG, "录音结束");
            });
        } else if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_FINISH)) {
            // 识别结束
            activity.runOnUiThread(() -> {
                recognitionStateText.setEnabled(true);
                Log.d(TAG, "识别结束");
            });
        } else if (name.equals(SpeechConstant.CALLBACK_EVENT_ASR_ERROR)) {
            // 识别错误
            activity.runOnUiThread(() -> {
                recognitionStateText.setText("识别出错，请重试");
                Log.e(TAG, "识别错误: " + params);
            });
        }
    }


    /**
     * 停止语音识别（但不清理资源，等待识别结果）暂停识别使用。或者手动停止的时候使用
     */
    private void stopRecognition() {
        if (asr != null) {
            try {
                // 发送停止识别事件，等待最终结果
                asr.send(SpeechConstant.ASR_STOP, null, null, 0, 0);
                Activity activity = (Activity) context;
                activity.runOnUiThread(() -> {
                    recognitionStateText.setText("正在处理识别结果...");
                });
                Log.d(TAG, "已发送停止识别请求，等待最终结果...");
            } catch (Exception e) {
                Log.e(TAG, "停止识别失败", e);
            }
        }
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

    /**
     * 清理资源，收尾工作
     */
    private void stopRecognitionAndCleanup() {
        if (asr != null) {
            try {
                // 1. 停止识别
                asr.send(SpeechConstant.ASR_STOP, null, null, 0, 0);
                // 2. 停止录音（如果有的话）
                asr.send(SpeechConstant.ASR_CANCEL, null, null, 0, 0);
                // 3. 注销监听器（非常重要！）
                asr.unregisterListener(this);
                // 4. 释放资源
                asr = null;
                Log.d(TAG, "语音识别资源已释放");
            } catch (Exception e) {
                Log.e(TAG, "停止识别失败", e);
            }
        }
    }

    @Override
    public void dismiss() {
        stopRecognitionAndCleanup();
        stopVoiceSimulation();
        super.dismiss();
    }
    /**
     * 重写cancel方法（用户按返回键时调用）
     */
    @Override
    public void cancel() {
        stopRecognitionAndCleanup();
        stopVoiceSimulation();
        super.cancel();
    }



}
