package com.example.eyeandroidproject.Utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.rokid.security.glass3.open.sdk.GlassSdk;
import com.rokid.security.glass3.open.sdk.client.IServiceConnectionCallback;
import com.rokid.security.glass3.sdk.base.data.offlineCmd.bean.VoiceAction;
import com.rokid.security.glass3.sdk.base.data.offlineCmd.listener.IVoiceCallback;
import com.rokid.security.system.server.IClientCallback;
import com.rokid.security.system.server.offlineCmd.IOfflineCmdService;

import java.util.ArrayList;
import java.util.List;

/**
 * Rokid Glass3 眼镜端语音指令管理器。
 *
 * 背景：设备上没有标准的 Android 语音识别服务（RecognitionService），
 * 系统 SpeechRecognizer 无法工作（bindService 失败，destroy 时抛
 * "Service not registered"）。正确做法是使用 Rokid Glass3 SDK 的
 * 离线语音指令能力：注册指令词后，眼镜端语音服务本地匹配、直接回调。
 *
 * 用法：
 * 1. Application.onCreate 中调用 {@link #init(Context)}；
 * 2. 前台页面在 onResume 调用 {@link #setActiveListener}，onPause 调用
 * {@link #clearActiveListener} 认领指令分发；
 * 3. 指令回调统一切换到主线程后分发。
 */
public class RokidVoiceManager {

    private static final String TAG = "RokidVoice";
    private static final String CLIENT_ID = "EyeCheck";

    /**
     * 离线语音指令表：{指令词, 拼音}
     * 与 VoiceRecognitionHelper.matchCommand 的指令集保持一致。
     */
    private static final String[][] COMMANDS = {
            { "正常", "zheng chang" },
            { "异常", "yi chang" },
            { "下一步", "xia yi bu" },
            { "上一步", "shang yi bu" },
            { "返回", "fan hui" },
            { "登录", "deng lu" },
            { "拍照", "pai zhao" },
            { "确认", "que ren" },
            { "提交", "ti jiao" },
            { "首页", "shou ye" },
            { "指导书", "zhi dao shu" },
            { "备注", "bei zhu" },
            { "通话", "tong hua" },
    };

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static volatile boolean initialized = false;
    private static volatile boolean commandsRegistered = false;
    private static volatile VoiceRecognitionHelper.VoiceCommandListener activeListener;
    /** true = Rokid SDK 服务可用（眼镜端），false = 降级到系统 SpeechRecognizer */
    private static volatile boolean rokidAvailable = false;

    private RokidVoiceManager() {
    }

    /**
     * 是否已接入 Rokid Glass3 离线语音指令。
     * 非 Rokid 设备（如手机调试）返回 false，此时 BaseVoiceActivity 会
     * 回退到系统 SpeechRecognizer 通道（已做 destroy 防御性处理）。
     */
    public static boolean isRokidAvailable() {
        return rokidAvailable;
    }

    /**
     * 初始化 SDK 并绑定 Rokid 系统服务。重复调用安全。
     */
    public static synchronized void init(Context context) {
        if (initialized) {
            return;
        }
        initialized = true;
        final Context appContext = context.getApplicationContext();
        try {
            GlassSdk.bindSecurityService(appContext, new IServiceConnectionCallback() {
                @Override
                public void onServiceConnected() {
                    rokidAvailable = true;
                    Log.i(TAG, "Rokid SDK 服务已连接");
                    try {
                        GlassSdk.registerClient(CLIENT_ID, new IClientCallback.Stub() {
                            @Override
                            public void onReady() {
                                Log.i(TAG, "Rokid SDK 客户端已就绪");
                                registerOfflineCommands();
                            }
                        });
                    } catch (Throwable t) {
                        Log.e(TAG, "注册 Rokid 客户端失败", t);
                    }
                }

                @Override
                public void onServiceDisconnected() {
                    rokidAvailable = false;
                    Log.w(TAG, "Rokid SDK 服务断开连接");
                    commandsRegistered = false;
                }

                @Override
                public void onBindingDied() {
                    rokidAvailable = false;
                    Log.w(TAG, "Rokid SDK 服务绑定死亡");
                    commandsRegistered = false;
                }
            });
            Log.i(TAG, "Rokid SDK 初始化已发起, isReady=" + GlassSdk.isReady());

            // 3 秒后仍未连上 → 判定为非 Rokid 设备或服务未运行，降级到系统通道
            MAIN_HANDLER.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!rokidAvailable) {
                        Log.i(TAG, "Rokid SDK 服务 3s 内未连接，降级到系统 SpeechRecognizer 通道");
                    }
                }
            }, 3000);
        } catch (Throwable t) {
            rokidAvailable = false;
            Log.w(TAG, "Rokid SDK 初始化失败（可能非 Rokid 设备）: " + t.getMessage());
        }
    }

    /**
     * 注册全部离线语音指令。就绪后调用；失败不影响应用运行。
     */
    private static void registerOfflineCommands() {
        if (commandsRegistered) {
            return;
        }
        try {
            IOfflineCmdService cmdService = GlassSdk.getGlassOfflineCmdService();
            if (cmdService == null) {
                Log.w(TAG, "离线语音指令服务不可用");
                return;
            }
            List<VoiceAction> actions = new ArrayList<>();
            for (String[] pair : COMMANDS) {
                final String command = pair[0];
                actions.add(new VoiceAction(command, pair[1], new IVoiceCallback.Stub() {
                    @Override
                    public void onVoiceTriggered() {
                        dispatchCommand(command);
                    }
                }));
            }
            try {
                cmdService.removeAll();
            } catch (Throwable ignored) {
            }
            cmdService.addAll(actions);
            commandsRegistered = true;
            Log.i(TAG, "已注册 " + actions.size() + " 条离线语音指令");
        } catch (Throwable t) {
            Log.e(TAG, "注册离线语音指令失败", t);
        }
    }

    /**
     * 前台页面认领指令分发（onResume 调用）。
     */
    public static void setActiveListener(VoiceRecognitionHelper.VoiceCommandListener listener) {
        activeListener = listener;
    }

    /**
     * 页面放弃指令分发（onPause 调用）。
     */
    public static void clearActiveListener(VoiceRecognitionHelper.VoiceCommandListener listener) {
        if (activeListener == listener) {
            activeListener = null;
        }
    }

    /**
     * 指令触发在 Binder 线程，统一切换主线程后分发给前台页面。
     */
    private static void dispatchCommand(final String command) {
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                VoiceRecognitionHelper.VoiceCommandListener listener = activeListener;
                if (listener == null) {
                    Log.d(TAG, "收到语音指令但无前台监听页: " + command);
                    return;
                }
                Log.i(TAG, "触发语音指令: " + command);
                listener.onCommand(command);
            }
        });
    }
}
