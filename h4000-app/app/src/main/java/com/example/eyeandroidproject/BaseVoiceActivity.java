package com.example.eyeandroidproject;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eyeandroidproject.Utils.RokidVoiceManager;
import com.example.eyeandroidproject.Utils.VoiceRecognitionHelper;

/**
 * 带语音返回/首页功能的Activity基类
 * 子类只需继承此类，自动获得语音"返回"和"首页"支持
 *
 * 语音来源有两路，最终都汇入 handleVoiceCommand：
 * 1. Rokid Glass3 离线语音指令（设备端主通道，见 RokidVoiceManager）
 * 2. 系统 SpeechRecognizer（非 Rokid 设备上的回退通道）
 */
public class BaseVoiceActivity extends AppCompatActivity {

    protected VoiceRecognitionHelper voiceRecognition;
    private static final String TAG = "BaseVoiceActivity";
    private VoiceRecognitionHelper.VoiceCommandListener voiceCmdListener;
    protected final Handler voiceHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 指令监听器始终创建，统一分发到 handleVoiceCommand
        voiceCmdListener = createVoiceCommandListener();
    }

    private VoiceRecognitionHelper.VoiceCommandListener createVoiceCommandListener() {
        return new VoiceRecognitionHelper.VoiceCommandListener() {
            @Override
            public void onCommand(String command) {
                runOnUiThread(() -> handleVoiceCommand(command));
            }

            @Override
            public void onError(String error) {
                Log.w(TAG, "语音错误: " + error);
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 无论 Rokid 是否已连上，都注册监听（连上后自动分发）
        if (voiceCmdListener != null) {
            RokidVoiceManager.setActiveListener(voiceCmdListener);
        }
        // 延迟 3 秒启动 ASR，避免与摄像头初始化的 native 线程冲突导致 SIGSEGV
        if (!RokidVoiceManager.isRokidAvailable() && voiceRecognition == null) {
            android.util.Log.i(TAG, "onResume: 计划 3 秒后启动 ASR");
            voiceHandler.postDelayed(() -> {
                if (canStartVoiceRecognition() && !isFinishing() && !isDestroyed() && voiceRecognition == null) {
                    try {
                        android.util.Log.i(TAG, "开始创建 VoiceRecognitionHelper");
                        voiceRecognition = new VoiceRecognitionHelper(this);
                        android.util.Log.i(TAG, "VoiceRecognitionHelper 创建完成，开始 startListening");
                        voiceRecognition.startListening(voiceCmdListener);
                        android.util.Log.i(TAG, "startListening 调用完成");
                    } catch (Exception e) {
                        android.util.Log.e(TAG, "启动语音识别失败", e);
                    }
                } else {
                    android.util.Log.i(TAG, "跳过 ASR 启动: isFinishing=" + isFinishing() + " isDestroyed=" + isDestroyed()
                            + " voiceRecognition=" + (voiceRecognition != null));
                }
            }, 3000);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        voiceHandler.removeCallbacksAndMessages(null);
        if (voiceCmdListener != null) {
            RokidVoiceManager.clearActiveListener(voiceCmdListener);
        }
        if (voiceRecognition != null) {
            voiceRecognition.release();
            voiceRecognition = null;
        }
    }

    protected boolean canStartVoiceRecognition() {
        return true;
    }

    protected static String normalizeVoiceCommand(String command) {
        return command.replaceAll("[\\p{Punct}\\s，。！？、,.!?]", "").trim();
    }

    protected void handleVoiceCommand(String command) {
        String cleanCmd = normalizeVoiceCommand(command);
        android.util.Log.d("BaseVoiceActivity", "语音指令(原始): " + command + " 清洗后: " + cleanCmd);
        switch (cleanCmd) {
            case "返回":
                onBackPressed();
                break;
            case "首页":
                goHome();
                break;
            default:
                // 交给子类处理（如 CheckActivityBase 处理"正常""异常"等）
                if (!handleExtraCommand(cleanCmd)) {
                    android.util.Log.d("BaseVoiceActivity", "未匹配的指令: " + cleanCmd);
                }
                break;
        }
    }

    /**
     * 子类覆写此方法处理额外语音指令（正常/异常/下一步/上一步等）
     * 
     * @return true 表示已处理，false 表示未匹配
     */
    protected boolean handleExtraCommand(String command) {
        return false;
    }

    protected void goHome() {
        android.content.Intent intent = new android.content.Intent(this, HomeActivity.class);
        intent.setFlags(
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /**
     * 暂停语音识别（用于打开相机等需要独占音频的场景，避免 native ASR SIGSEGV）
     * 调用方应在暂停后延迟至少 1 秒再操作 CameraX，确保 ASR native 线程完全退出
     */
    protected void pauseVoiceRecognition() {
        if (voiceRecognition != null) {
            try {
                voiceRecognition.release();
            } catch (Exception e) {
                android.util.Log.w(TAG, "暂停语音识别失败: " + e.getMessage());
            }
            voiceRecognition = null;
            android.util.Log.i(TAG, "语音识别已暂停（相机模式）");
        }
    }

    /**
     * 恢复语音识别（延迟 5 秒，确保 CameraX 解绑/重绑完成且 native 线程稳定）
     */
    protected void resumeVoiceRecognition() {
        if (RokidVoiceManager.isRokidAvailable()) {
            return;
        }
        voiceHandler.postDelayed(() -> {
            if (canStartVoiceRecognition() && !isFinishing() && !isDestroyed() && voiceRecognition == null) {
                try {
                    voiceRecognition = new VoiceRecognitionHelper(this);
                    voiceRecognition.startListening(voiceCmdListener);
                    android.util.Log.i(TAG, "语音识别已恢复");
                } catch (Exception e) {
                    android.util.Log.e(TAG, "恢复语音识别失败", e);
                }
            }
        }, 5000);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (voiceRecognition != null) {
            voiceRecognition.release();
            voiceRecognition = null;
        }
    }
}
