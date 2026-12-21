package com.example.eyeandroidproject;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import com.example.eyeandroidproject.Utils.CameraVoiceService;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.example.eyeandroidproject.constants.BuildVoiceConfig;
import com.example.eyeandroidproject.Utils.RokidVoiceManager;
import com.example.eyeandroidproject.Utils.VoiceRecognitionHelper;

/**
 * 带语音返回/首页功能的Activity基类
 * 子类只需继承此类，自动获得语音"返回"和"首页"支持
 *
 * 语音来源有两路，最终都汇入 handleVoiceCommand：
 * 1. Rokid Glass3 离线语音指令（设备端主通道，见 RokidVoiceManager）
 * 2. 百度在线 ASR（H4000）
 */
public class BaseVoiceActivity extends AppCompatActivity {

    private VoiceRecognitionHelper voiceRecognition;
    private ServiceConnection cameraConnection;
    private Messenger cameraEngine;
    private boolean dictating;

    protected boolean useCameraVoiceService() { return false; }

    protected void setDictating(boolean enabled) {
        dictating = enabled;
        sendMode(CameraVoiceService.DICTATE, null);
    }

    private void sendMode(int what, Messenger reply) {
        if (cameraEngine == null) return;
        Message msg = Message.obtain(null, what, dictating ? 1 : 0, 0);
        msg.replyTo = reply;
        try { cameraEngine.send(msg); }
        catch (RemoteException e) { Log.w(TAG, "Voice service disconnected"); }
    }

    private void connectCameraVoice() {
        if (cameraConnection != null || !BuildVoiceConfig.isConfigured()
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return;
        cameraConnection = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                if (cameraConnection != this) return;
                cameraEngine = new Messenger(binder);
                Messenger reply = new Messenger(new Handler(Looper.getMainLooper(), msg -> {
                    if (cameraConnection == this && msg.what == CameraVoiceService.COMMAND) {
                        voiceCmdListener.onCommand(msg.getData().getString("text", ""));
                    }
                    return true;
                }));
                sendMode(CameraVoiceService.LISTEN, reply);
            }
            @Override public void onServiceDisconnected(ComponentName name) { cameraEngine = null; }
        };
        int flags = BIND_AUTO_CREATE;
        if (android.os.Build.VERSION.SDK_INT >= 30) flags |= BIND_INCLUDE_CAPABILITIES;
        if (!bindService(new Intent(this, CameraVoiceService.class), cameraConnection, flags)) {
            cameraConnection = null;
            Log.e(TAG, "Camera voice service unavailable");
        }
    }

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
                runOnUiThread(() -> {
                    if (getLifecycle().getCurrentState() == androidx.lifecycle.Lifecycle.State.RESUMED
                            && !isFinishing() && canStartVoiceRecognition()) {
                        handleVoiceCommand(command);
                    }
                });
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
        if (!RokidVoiceManager.isRokidAvailable() && useCameraVoiceService()) {
            connectCameraVoice();
            return;
        }
        // 非巡检页沿用原来的启动时序。
        if (!RokidVoiceManager.isRokidAvailable() && voiceRecognition == null) {
            android.util.Log.i(TAG, "onResume: 计划 3 秒后启动 ASR");
            voiceHandler.postDelayed(() -> {
                if (canListenNow()) {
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
        if (cameraConnection != null) {
            unbindService(cameraConnection);
            cameraConnection = null;
            cameraEngine = null;
        }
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

    private boolean canListenNow() {
        return !isFinishing() && !isDestroyed() && voiceRecognition == null
                && getLifecycle().getCurrentState() == androidx.lifecycle.Lifecycle.State.RESUMED
                && canStartVoiceRecognition() && BuildVoiceConfig.isConfigured()
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    protected boolean canStartVoiceRecognition() {
        return true;
    }

    protected static String normalizeVoiceCommand(String command) {
        return command.replaceAll("[\\p{Punct}\\s，。！？、,.!?]", "").trim();
    }

    protected void handleVoiceCommand(String command) {
        String cleanCmd = normalizeVoiceCommand(command);

        switch (cleanCmd) {
            case "返回":
                onBackPressed();
                break;
            case "首页":
                goHome();
                break;
            default:
                handleExtraCommand(cleanCmd);
        }
    }

    protected boolean handleExtraCommand(String command) {
        return pressNamed(getWindow().getDecorView(), command);
    }

    protected static boolean press(View view) {
        return view != null && view.isShown() && view.isEnabled() && view.isClickable()
                && view.getAlpha() > 0 && view.performClick();
    }

    protected static boolean pressNamed(View view, String name) {
        if (view == null || !view.isShown() || name.isEmpty()) return false;
        if (view instanceof Button && name.equals(normalizeVoiceCommand(((Button)view).getText().toString()))) {
            return press(view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (pressNamed(group.getChildAt(i), name)) return true;
            }
        }
        return false;
    }

    protected void goHome() {
        android.content.Intent intent = new android.content.Intent(this, HomeActivity.class);
        intent.setFlags(
                android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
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
