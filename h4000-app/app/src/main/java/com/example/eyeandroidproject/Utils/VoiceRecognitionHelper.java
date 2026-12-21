package com.example.eyeandroidproject.Utils;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.baidu.speech.EventListener;
import com.baidu.speech.EventManager;
import com.baidu.speech.EventManagerFactory;
import com.baidu.speech.asr.SpeechConstant;
import com.baidu.speech.core.BDSSDKLoader;
import com.example.eyeandroidproject.constants.BuildVoiceConfig;

import org.json.JSONObject;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 语音识别助手 - 直接使用百度 ASR EventManager API
 * <p>
 * 不走系统 SpeechRecognizer 通道（百度 SDK 强制 exported=false 无法 bind），
 * 而是直接调用百度 EventManager.send(ASR_START) 实现语音识别。
 */
public class VoiceRecognitionHelper implements EventListener {

    private static final String TAG = "VoiceRecognition";

    private static final String ASR_NAME = "asr";

    /** 预定义语音指令，用于热词上传 */
    private static final String[] COMMAND_WORDS = {
            "切换流程","列控巡检","车辆巡检","日常巡检","确认切换","开始巡检","重新同步","取消切换",
            "正常", "异常", "下一步", "上一步", "返回",
            "拍照", "确认", "提交", "首页", "指导书", "备注", "通话", "登录"
    };

    private final Context context;
    private EventManager asrManager;
    private VoiceCommandListener listener;
    private boolean isListening = false;
    private boolean commandDispatchedForUtterance;
    private boolean isEnabled = true;
    private long suppressUntil = 0;

    private static final long COMMAND_RECORDING_LIMIT_MS = 2200;
    private static final int DNN_END_SILENCE_MS = 450;
    private static final long DNN_RESTART_INTERVAL_MS = 700;
    private static final long ASR_EXIT_SETTLE_MS = 120;
    private static final int ERR_SPEECH_TIMEOUT = 6;
    private static final int ERR_NO_MATCH = 7;

    private boolean vadDnnAvailable;
    /** 热词是否已上传成功 */
    private boolean hotwordsUploaded = false;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable restartRunnable = this::restartIfNeeded;
    // 兜底超时：VAD 未检测到语音结束时强制停止
    private final Runnable stopRunnable = () -> {
        if (asrManager != null && isListening) {
            try {
                asrManager.send(SpeechConstant.ASR_STOP, "{}", null, 0, 0);
                Log.d(TAG, "已发送 ASR_STOP（兜底超时）");
            } catch (Exception e) {
                Log.w(TAG, "发送 ASR_STOP 失败: " + e.getMessage());
            }
        }
    };
    private long lastRestartTime = 0;
    private static final long TOUCH_RESTART_INTERVAL_MS = 1500;
    private int consecutiveErrors = 0;
    private static final int MAX_CONSECUTIVE_ERRORS = 10; // 连续错误超过此值则停止重试

    /**
     * 语音指令回调
     */
    public interface VoiceCommandListener {
        void onCommand(String command);

        void onError(String error);
    }

    public VoiceRecognitionHelper(Context context) {
        this.context = context.getApplicationContext();
        String nativeDir = this.context.getApplicationInfo().nativeLibraryDir;
        // 仅为本次验证的 H4000 启用 DNN，其他机型沿用原来的录音模式。
        vadDnnAvailable = "H4000".equalsIgnoreCase(Build.MODEL) && nativeDir != null
                && new File(nativeDir, "libvad.dnn.so").isFile();
        initBaiduSDK();
    }

    /**
     * 初始化百度 ASR SDK（加载 native 库 + 创建 EventManager）
     */
    private void initBaiduSDK() {
        try {
            // 1. 加载百度 native 库（libBaiduSpeechSDK.so 等）
            BDSSDKLoader.loadLibraries();
            BDSSDKLoader.setJavaContext(context);
            // 设置可写路径（SDK 内部需要）
            String tmpPath = context.getFilesDir().getAbsolutePath();
            BDSSDKLoader.setWriteableTempPath(tmpPath);
            BDSSDKLoader.setWriteableLibraryDataPath(tmpPath);
            BDSSDKLoader.setWriteableUserDataPath(tmpPath);
            Log.i(TAG, "百度 native 库加载成功");

            // 2. 创建 EventManager
            asrManager = EventManagerFactory.create(context, ASR_NAME);
            if (asrManager == null) {
                Log.e(TAG, "EventManagerFactory.create 返回 null");
                return;
            }
            asrManager.registerListener(this);
            Log.i(TAG, "百度 ASR EventManager 初始化成功");
        } catch (Exception e) {
            Log.e(TAG, "百度 ASR 初始化失败: " + e.getMessage());
            asrManager = null;
        }
    }

    /**
     * 构建 ASR 启动参数（包含百度鉴权信息）
     * 优先使用 VAD_DNN（DNN 神经网络端点检测，对短指令更准确），
     * 若 VAD_DNN 不可用则降级到 VAD_TOUCH。
     */
    private Map<String, Object> buildAsrParams() {
        Map<String, Object> params = new HashMap<>(BuildVoiceConfig.getParam());
        params.put(SpeechConstant.ACCEPT_AUDIO_VOLUME, false);
        // 禁用标点符号，避免短指令被加上句号导致匹配失败
        params.put(SpeechConstant.DISABLE_PUNCTUATION, true);
        if (vadDnnAvailable) {
            // VAD_DNN: 使用 DNN 神经网络进行端点检测，准确区分语音和噪声
            params.put(SpeechConstant.VAD, SpeechConstant.VAD_DNN);
            params.put(SpeechConstant.VAD_ENDPOINT_TIMEOUT, DNN_END_SILENCE_MS);
        } else {
            // TOUCH 模式由录音计时器发送 ASR_STOP，不支持静音断句。
            params.put(SpeechConstant.VAD, SpeechConstant.VAD_TOUCH);
        }
        return params;
    }

    /**
     * 上传 12 条语音指令作为热词，提升短指令识别率。
     * 百度 ASR 会将这些词作为优先匹配候选。
     */
    private void uploadHotwords() {
        if (asrManager == null || hotwordsUploaded)
            return;
        try {
            StringBuilder words = new StringBuilder();
            for (int i = 0; i < COMMAND_WORDS.length; i++) {
                if (i > 0)
                    words.append("\n");
                words.append(COMMAND_WORDS[i]);
            }
            JSONObject json = new JSONObject();
            json.put("r", "1"); // 1=重新生成热词表
            json.put("k", words.toString());
            asrManager.send(SpeechConstant.UPLOADER_START, json.toString(), null, 0, 0);
            Log.i(TAG, "热词上传已发起: " + words);
        } catch (Exception e) {
            Log.w(TAG, "热词上传失败: " + e.getMessage());
        }
    }

    /**
     * 开始持续监听
     */
    public void startListening(VoiceCommandListener listener) {
        this.listener = listener;
        this.consecutiveErrors = 0; // 重置错误计数

        if (asrManager == null) {
            Log.w(TAG, "百度 ASR 未初始化，尝试重新初始化");
            initBaiduSDK();
            if (asrManager == null) {
                if (listener != null) {
                    listener.onError("语音识别引擎不可用");
                }
                return;
            }
        }

        // 先上传热词（仅一次），再启动 ASR
        if (!hotwordsUploaded) {
            uploadHotwords();
        }

        try {
            JSONObject paramsJson = new JSONObject(buildAsrParams());
            commandDispatchedForUtterance = false;
            asrManager.send(SpeechConstant.ASR_START, paramsJson.toString(), null, 0, 0);
            isListening = true;
            Log.i(TAG, "百度 ASR 监听已启动 (VAD=" + (vadDnnAvailable ? "DNN" : "TOUCH") + ")");
        } catch (Exception e) {
            Log.e(TAG, "启动百度 ASR 失败: " + e.getMessage());
            if (listener != null) {
                listener.onError("启动失败: " + e.getMessage());
            }
        }
    }

    /**
     * 停止监听
     */
    public void stopListening() {
        isListening = false;
        mainHandler.removeCallbacks(restartRunnable);
        mainHandler.removeCallbacks(stopRunnable);

        if (asrManager != null) {
            try {
                asrManager.send(SpeechConstant.ASR_CANCEL, "{}", null, 0, 0);
            } catch (Exception e) {
                Log.w(TAG, "取消 ASR 时异常: " + e.getMessage());
            }
        }
        Log.i(TAG, "语音监听已停止");
    }

    /**
     * 临时抑制语音（旋钮操作时调用）
     *
     * @param durationMs 抑制时长
     */
    public void suppress(long durationMs) {
        suppressUntil = System.currentTimeMillis() + durationMs;
    }

    private boolean isSuppressed() {
        return System.currentTimeMillis() < suppressUntil;
    }

    /**
     * 暂停/恢复
     */
    public void setEnabled(boolean enabled) {
        this.isEnabled = enabled;
    }

    public boolean isListening() {
        return isListening;
    }

    /**
     * 释放资源
     */
    public void release() {
        stopListening();
        if (asrManager != null) {
            try {
                asrManager.unregisterListener(this);
            } catch (Exception e) {
                Log.w(TAG, "注销监听器异常: " + e.getMessage());
            }
        }
        listener = null;
    }

    // === EventListener 回调 ===

    @Override
    public void onEvent(String name, String params, byte[] data, int offset, int length) {
        if (name == null)
            return;

        switch (name) {
            case SpeechConstant.CALLBACK_EVENT_ASR_READY:
                Log.d(TAG, "ASR 引擎就绪，等待语音");
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_BEGIN:
                Log.d(TAG, "检测到语音开始");
                // 短指令的录音上限。DNN 通常会先在说话结束后自动断句。
                mainHandler.removeCallbacks(stopRunnable);
                mainHandler.postDelayed(stopRunnable, COMMAND_RECORDING_LIMIT_MS);
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_END:
                Log.d(TAG, "语音结束");
                // DNN 自动断句；TOUCH 模式仍需手动结束录音。
                mainHandler.removeCallbacks(stopRunnable);
                if (!vadDnnAvailable && asrManager != null && isListening) {
                    try {
                        asrManager.send(SpeechConstant.ASR_STOP, "{}", null, 0, 0);
                        Log.d(TAG, "已发送 ASR_STOP（语音自然结束）");
                    } catch (Exception e) {
                        Log.w(TAG, "发送 ASR_STOP 失败: " + e.getMessage());
                    }
                }
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_PARTIAL:
                // 百度 ASR 的识别结果在 PARTIAL 事件中（result_type=final 是最终结果）
                Log.d(TAG, "ASR_PARTIAL params=" + params);
                handleAsrPartial(params);
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_FINISH:
                // 最终识别结果
                Log.d(TAG, "ASR_FINISH params=" + params);
                handleAsrFinish(params);
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_ERROR:
                Log.e(TAG, "ASR 错误: " + params);
                handleAsrError(params);
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_EXIT:
                Log.d(TAG, "ASR 引擎退出");
                mainHandler.removeCallbacks(stopRunnable);
                // 引擎完全退出后立即重启，避免 ASR Engine is busy
                if (isListening) {
                    mainHandler.removeCallbacks(restartRunnable);
                    mainHandler.postDelayed(restartRunnable, ASR_EXIT_SETTLE_MS);
                }
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_LOADED:
                Log.i(TAG, "热词/语法加载完成: " + params);
                hotwordsUploaded = true;
                break;

            case SpeechConstant.CALLBACK_EVENT_ASR_UNLOADED:
                Log.i(TAG, "热词/语法已卸载: " + params);
                break;

            default:
                // 捕获上传相关回调
                if (name != null && name.contains("upload")) {
                    Log.i(TAG, "热词上传回调: " + name + " params=" + params);
                    if (name.contains("complete") || name.contains("finish")) {
                        hotwordsUploaded = true;
                    }
                } else {
                    Log.v(TAG, "ASR event: " + name + " params=" + params);
                }
                break;
        }
    }

    /**
     * 处理 ASR_PARTIAL 事件（百度 ASR 的实际识别结果在此事件中）
     * 对 partial_result（中间结果）也做匹配：短指令可能只在 partial 中出现，
     * final_result 因服务端置信度不足被丢弃。
     */
    private void handleAsrPartial(String params) {
        if (!isListening || commandDispatchedForUtterance) {
            return;
        }
        try {
            JSONObject json = new JSONObject(params);
            String resultType = json.optString("result_type", "");
            // 百度 ASR 的 result_type: "partial_result"(中间结果) / "final_result"(最终结果)
            String bestResult = json.optString("best_result", "");
            if (bestResult.isEmpty()) {
                // 尝试从 results_recognition 取
                String rec = json.optString("results_recognition", "");
                if (!rec.isEmpty()) {
                    bestResult = rec.split(",")[0];
                }
            }

            if (bestResult.isEmpty())
                return;

            if (resultType.startsWith("final")) {
                // final_result：直接触发
                Log.i(TAG, "识别结果(final): " + bestResult);
                consecutiveErrors = 0;
                commandDispatchedForUtterance = true;
                if (listener != null)
                    listener.onCommand(bestResult);
            } else if (resultType.startsWith("partial")) {
                // partial_result：仅在匹配已知指令时触发，避免误触发
                if (matchesKnownCommand(bestResult)) {
                    Log.i(TAG, "识别结果(partial匹配): " + bestResult);
                    consecutiveErrors = 0;
                    commandDispatchedForUtterance = true;
                    if (listener != null)
                        listener.onCommand(bestResult);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "解析 ASR_PARTIAL 失败: " + e.getMessage() + " params=" + params);
        }
    }

    /**
     * 检查识别结果是否匹配 可提前触发的预定义指令（包含模糊匹配）
     */
    private boolean matchesKnownCommand(String text) {
        if (text == null || text.isEmpty())
            return false;
        // 去除标点和空格
        String clean = text.replaceAll("[\\p{Punct}\\s，。！？、,.!?]", "").trim();
        for (String cmd : COMMAND_WORDS) {
            // 等待完整登录口令，避免识别未结束时误提交。
            if (!"登录".equals(cmd) && clean.contains(cmd))
                return true;
        }
        // 常见近义词/谐音匹配
        return clean.contains("没问题") || clean.contains("故障") || clean.contains("不正常")
                || clean.contains("下一页") || clean.contains("上一页") || clean.contains("继续")
                || clean.contains("照相") || clean.contains("确定") || clean.contains("完成")
                || clean.contains("主页") || clean.contains("手册") || clean.contains("指南")
                || clean.contains("标注") || clean.contains("呼叫");
    }

    /**
     * 处理 ASR_FINISH 事件（仅状态，不含识别结果）
     */
    private void handleAsrFinish(String params) {
        try {
            JSONObject json = new JSONObject(params);
            int error = json.optInt("error", 0);
            String desc = json.optString("desc", "");
            if (error == 0 || isIdleRecognitionResult(error, desc)) {
                consecutiveErrors = 0;
            } else {
                consecutiveErrors++;
                Log.w(TAG, "ASR_FINISH 带错误: error=" + error + " desc=" + desc);
                fallbackIfVadUnavailable(desc);
            }
        } catch (Exception e) {
            Log.w(TAG, "解析 ASR_FINISH 结果失败: " + e.getMessage() + " params=" + params);
        }
        // 连续错误过多则停止自动重启
        if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
            Log.e(TAG, "ASR 连续错误 " + consecutiveErrors + " 次，停止自动重启");
            stopListening();
            return;
        }
        // 不在此处重启，等 ASR_EXIT 事件再重启（避免 ASR Engine is busy）
    }

    /**
     * 处理 ASR_ERROR 事件
     */
    private void handleAsrError(String params) {
        try {
            JSONObject json = new JSONObject(params);
            int code = json.optInt("error", -1);
            String desc = json.optString("desc", "unknown");
            if (isIdleRecognitionResult(code, desc)) {
                return;
            }
            Log.e(TAG, "ASR 错误码=" + code + " desc=" + desc);
            fallbackIfVadUnavailable(desc);
        } catch (Exception e) {
            Log.e(TAG, "解析 ASR 错误失败: " + e.getMessage());
        }
        // 不在此处重启，等 ASR_EXIT 事件再重启（避免 ASR Engine is busy）
    }

    private boolean isIdleRecognitionResult(int error, String description) {
        // 本版本 SDK 也会用 error=3 报告静音，不能仅凭错误码降级。
        return error == ERR_SPEECH_TIMEOUT || error == ERR_NO_MATCH
                || description.toLowerCase(Locale.ROOT).contains("vad detect no speech");
    }

    private void fallbackIfVadUnavailable(String description) {
        String message = description.toLowerCase(Locale.ROOT);
        if (vadDnnAvailable && message.contains("vad")
                && (message.contains("load") || message.contains("init")
                        || message.contains("model") || message.contains("not supported"))) {
            Log.w(TAG, "VAD_DNN 不可用，降级到 VAD_TOUCH");
            vadDnnAvailable = false;
            consecutiveErrors = 0;
        }
    }

    // === 内部方法 ===

    private void restartIfNeeded() {
        if (!isListening || asrManager == null)
            return;

        // 防止快速重启死循环：距离上次重启必须超过最小间隔
        long now = System.currentTimeMillis();
        long elapsed = now - lastRestartTime;
        long interval = vadDnnAvailable ? DNN_RESTART_INTERVAL_MS : TOUCH_RESTART_INTERVAL_MS;
        if (consecutiveErrors > 0) {
            interval = 3000;
        }
        long delay = Math.max(0, interval - elapsed);

        mainHandler.removeCallbacks(restartRunnable);
        mainHandler.postDelayed(() -> {
            if (!isListening || asrManager == null)
                return;
            try {
                JSONObject paramsJson = new JSONObject(buildAsrParams());
                commandDispatchedForUtterance = false;
                asrManager.send(SpeechConstant.ASR_START, paramsJson.toString(), null, 0, 0);
                lastRestartTime = System.currentTimeMillis();
            } catch (Exception e) {
                Log.e(TAG, "重启 ASR 监听失败，3秒后重试: " + e.getMessage());
                mainHandler.postDelayed(restartRunnable, 3000);
            }
        }, delay);
    }
}
