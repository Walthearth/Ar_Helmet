package com.example.eyeandroidproject;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserManager;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.eyeandroidproject.API.SignalingClient;
import com.example.eyeandroidproject.Manager.UserInfoManager;
import com.example.eyeandroidproject.Utils.ServerAddressStore;
import com.example.eyeandroidproject.constants.RequestConstants;
import com.example.eyeandroidproject.OV.OnlineUser;
import com.example.eyeandroidproject.OV.SignalMessage;
import com.example.eyeandroidproject.adapter.OnlineUserAdapter;
import com.example.eyeandroidproject.view.AiBoxOverlayView;
import com.example.eyeandroidproject.view.AnnotationOverlayView;

import org.webrtc.AudioSource;
import org.webrtc.AudioTrack;
import org.webrtc.Camera2Enumerator;
import org.webrtc.DataChannel;
import org.webrtc.DefaultVideoDecoderFactory;
import org.webrtc.DefaultVideoEncoderFactory;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.MediaStreamTrack;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.RtpSender;
import org.webrtc.RtpTransceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoDecoderFactory;
import org.webrtc.VideoEncoderFactory;
import org.webrtc.VideoSource;
import org.webrtc.VideoTrack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CallActivity extends BaseVoiceActivity {
    private static final String TAG = "CallActivity";
    private static final int PERMISSION_REQUEST_CODE = 100;
    /** 编译期开关：置为 false 即关闭“Web 端 AI 结果回传叠加”，行为完全回到接入前 */
    private static final boolean AI_OVERLAY_ENABLED = true;
    /** 超过该时长没有新的识别结果则清空叠加层 */
    private static final long AI_BOX_TIMEOUT_MS = 2000L;
    /** 复用 annotation 通道时用于区分 AI 结果的 action */
    private static final String AI_ACTION = "ai-detection";
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.MODIFY_AUDIO_SETTINGS
    };

    // UI Components
    private TextView userIdText, statusText;
    private RelativeLayout videoContainer;
    private LinearLayout userListContainer;
    private RecyclerView recyclerOnlineUsers;
    private OnlineUserAdapter userAdapter;
    private SurfaceViewRenderer localVideoView, remoteVideoView;
    private AnnotationOverlayView annotationOverlay;
    private AiBoxOverlayView aiBoxOverlay;
    private Button hangupButton, audioButton, videoButton;

    // User Info
    private String userId, username, displayName;

    // WebRTC
    private PeerConnectionFactory factory;
    private PeerConnection peerConnection;
    private EglBase eglBase;
    private VideoCapturer videoCapturer;
    private VideoTrack localVideoTrack;
    private AudioTrack localAudioTrack;
    private boolean audioEnabled = true;
    private boolean videoEnabled = true;

    // Signaling
    private SignalingClient signalingClient;
    private String currentCallUserId;
    private String currentRoomId;
    private boolean isInCall = false;
    private boolean isCallInitiator = false;  // 🔧 标记是否是呼叫发起方
    private AlertDialog incomingCallDialog;  // 🔧 保存来电对话框引用，用于在对方挂断时关闭

    private Handler mainHandler;

    /** AI 叠加层超时清空（主线程） */
    private final Runnable aiBoxClearRunnable = new Runnable() {
        @Override
        public void run() {
            if (aiBoxOverlay != null) {
                aiBoxOverlay.clear();
                Log.d(TAG, "⏱️ AI 识别框超时（" + AI_BOX_TIMEOUT_MS + "ms 无新结果），已清空");
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mainHandler = new Handler(Looper.getMainLooper());
        setContentView(R.layout.activity_main_call);

        UserInfoManager userInfoManager = new UserInfoManager(this);
        // 获取登录信息
        userId = String.valueOf(userInfoManager.getUserId());
        username = userInfoManager.getUserName();
        displayName = userInfoManager.getDisplayName();

        if (userId == null) {
            Toast.makeText(this, "您当前未登录！", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        initViews();
        checkPermissions();
    }

    private void initViews() {
        userIdText = findViewById(R.id.userIdText);
        statusText = findViewById(R.id.statusText);
        videoContainer = findViewById(R.id.video_container);
        userListContainer = findViewById(R.id.user_list_container);
        recyclerOnlineUsers = findViewById(R.id.recycler_online_users);
        localVideoView = findViewById(R.id.localVideoView);
        remoteVideoView = findViewById(R.id.remoteVideoView);
        annotationOverlay = findViewById(R.id.annotationOverlay);
        aiBoxOverlay = findViewById(R.id.aiBoxOverlay);
        if (aiBoxOverlay != null && !AI_OVERLAY_ENABLED) {
            aiBoxOverlay.setVisibility(View.GONE);
        }
        hangupButton = findViewById(R.id.hangupButton);
        audioButton = findViewById(R.id.audioButton);
        videoButton = findViewById(R.id.videoButton);
        // 返回按钮
        Button backButton = findViewById(R.id.backButton);
        if (backButton != null) {
            backButton.setOnClickListener(v -> {
                hangup();
                finish();
            });
        }

        userIdText.setText("用户: " + displayName);
        statusText.setText("状态: 正在连接...");

        // 设置RecyclerView
        recyclerOnlineUsers.setLayoutManager(new LinearLayoutManager(this));
        userAdapter = new OnlineUserAdapter(this::onCallUserClicked);
        recyclerOnlineUsers.setAdapter(userAdapter);

        // 按钮事件
        hangupButton.setOnClickListener(v -> hangup());
        audioButton.setOnClickListener(v -> toggleAudio());
        videoButton.setOnClickListener(v -> toggleVideo());
        videoButton.setText("关闭摄像头");

        // 默认显示用户列表
        showUserList();
    }

    private void checkPermissions() {
        List<String> missingPermissions = new ArrayList<>();
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(permission);
            }
        }

        if (!missingPermissions.isEmpty()) {
            ActivityCompat.requestPermissions(this,
                    missingPermissions.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE);
        } else {
            onPermissionsGranted();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                onPermissionsGranted();
            } else {
                Toast.makeText(this, "需要权限才能使用", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }

    private void onPermissionsGranted() {
        initializeWebRTC();
        setupSignaling();
        waitForServerAddressThenConnect();
    }

    private void waitForServerAddressThenConnect() {
        String currentIp = ServerAddressStore.getServerIp();
        int currentPort = ServerAddressStore.getServerPort();
        Log.i(TAG, "当前服务器地址: " + currentIp + ":" + currentPort);

        // 如果 SharedPreferences 中有手动保存的地址（非默认），直接连接
        if (!ServerAddressStore.isUsingDefaultAddress()) {
            Log.i(TAG, "使用已保存的服务器地址，直接连接");
            statusText.setText("状态: 正在连接...");
            connectToServer();
            return;
        }

        // 默认地址也先尝试连接，同时监听 UDP 广播以支持动态切换
        Log.i(TAG, "使用默认地址连接，同时监听UDP广播...");
        statusText.setText("状态: 正在连接服务器...");
        connectToServer();

        // 注册 UDP 广播监听，收到新地址后重连
        ServerAddressStore.setAddressListener((ip, port) -> runOnUiThread(() -> {
            Log.i(TAG, "收到UDP广播新地址: " + ip + ":" + port + "，重新连接");
            statusText.setText("状态: 发现新服务器，重新连接...");
            endCall();
            connectToServer();
        }));
    }

    private void initializeWebRTC() {
        PeerConnectionFactory.InitializationOptions initOptions =
                PeerConnectionFactory.InitializationOptions.builder(this)
                        .setEnableInternalTracer(true)
                        .createInitializationOptions();
        PeerConnectionFactory.initialize(initOptions);

        eglBase = EglBase.create();

        // 🔧 关键修复：创建视频编解码器工厂（解决 setLocalDescription 失败问题）
        Log.d(TAG, "🔧 创建视频编解码器工厂...");
        VideoEncoderFactory encoderFactory = new DefaultVideoEncoderFactory(
                eglBase.getEglBaseContext(),
                true,  // enableIntelVp8Encoder
                true   // enableH264HighProfile
        );
        VideoDecoderFactory decoderFactory = new DefaultVideoDecoderFactory(eglBase.getEglBaseContext());
        Log.d(TAG, "✅ 编解码器工厂创建成功");

        PeerConnectionFactory.Options options = new PeerConnectionFactory.Options();
        factory = PeerConnectionFactory.builder()
                .setOptions(options)
                .setVideoEncoderFactory(encoderFactory)  // 🔧 添加编码器工厂
                .setVideoDecoderFactory(decoderFactory)  // 🔧 添加解码器工厂
                .createPeerConnectionFactory();

        Log.d(TAG, "✅ PeerConnectionFactory 创建成功（包含编解码器）");
        localVideoView.init(eglBase.getEglBaseContext(), null);
        localVideoView.setMirror(false);
        localVideoView.setZOrderMediaOverlay(false);
        startLocalVideo();
    }

    private void startLocalVideo() {
        Log.d(TAG, "启动本地视频");
        videoCapturer = createVideoCapturer();
        if (videoCapturer == null) {
            Log.e(TAG, "无法创建视频捕获器");
            return;
        }
        SurfaceTextureHelper surfaceTextureHelper =
                SurfaceTextureHelper.create("CaptureThread", eglBase.getEglBaseContext());
        VideoSource videoSource = factory.createVideoSource(videoCapturer.isScreencast());
        videoCapturer.initialize(surfaceTextureHelper, this, videoSource.getCapturerObserver());
        videoCapturer.startCapture(1280, 720, 30);
        localVideoTrack = factory.createVideoTrack("local_video", videoSource);
        localVideoTrack.addSink(localVideoView);
        AudioSource audioSource = factory.createAudioSource(new MediaConstraints());
        localAudioTrack = factory.createAudioTrack("local_audio", audioSource);
        localAudioTrack.setEnabled(audioEnabled);
        localVideoTrack.setEnabled(videoEnabled);
    }

    private VideoCapturer createVideoCapturer() {
        Camera2Enumerator enumerator = new Camera2Enumerator(this);
        String[] deviceNames = enumerator.getDeviceNames();
        // 优先使用后置摄像头
        for (String deviceName : deviceNames) {
            if (!enumerator.isFrontFacing(deviceName)) {
                VideoCapturer capturer = enumerator.createCapturer(deviceName, null);
                if (capturer != null) {
                    Log.d(TAG, "使用后置摄像头: " + deviceName);
                    return capturer;
                }
            }
        }

        // 如果没有后置，使用前置
        for (String deviceName : deviceNames) {
            if (enumerator.isFrontFacing(deviceName)) {
                VideoCapturer capturer = enumerator.createCapturer(deviceName, null);
                if (capturer != null) {
                    Log.d(TAG, "使用前置摄像头: " + deviceName);
                    return capturer;
                }
            }
        }
        return null;
    }

    private void setupSignaling() {
        signalingClient = new SignalingClient();
        signalingClient.addMessageListener("login_success", this::handleLoginSuccess);
        signalingClient.addMessageListener("online_users", this::handleOnlineUsers);
        signalingClient.addMessageListener("incoming_call", this::handleIncomingCall);
        signalingClient.addMessageListener("call_accepted", this::handleCallAnswer);
        signalingClient.addMessageListener("call_rejected", this::handleCallReject);
        signalingClient.addMessageListener("hangup", this::handleHangup);
        signalingClient.addMessageListener("peer_ready", this::handlePeerReady);
        signalingClient.addMessageListener("offer", this::handleOffer);
        signalingClient.addMessageListener("answer", this::handleAnswer);
        signalingClient.addMessageListener("ice_candidate", this::handleIceCandidate);
        signalingClient.addMessageListener("annotation", this::handleAnnotation);
        // Web 端 AI 识别结果回传（第一期）：未开启时完全不注册，行为与接入前一致
        if (AI_OVERLAY_ENABLED) {
            signalingClient.addMessageListener("ai_detection", this::handleAiDetection);
        }
    }

    private void connectToServer() {
        String wsUrl = RequestConstants.getWsUrl();
        Log.i(TAG, "当前通话信令IP: " + ServerAddressStore.getServerIp());
        Log.i(TAG, "开始连接WebSocket: " + wsUrl);
        statusText.setText("状态: 正在连接...");
        ServerAddressStore.clearAddressListener();
        signalingClient.connect(wsUrl, new SignalingClient.ConnectionListener() {

            @Override
            public void onConnected() {
                Log.d(TAG, "WebSocket已连接");
                runOnUiThread(() -> {
                    statusText.setText("状态: 正在登录...");
                    sendLoginMessage();
                });
            }

            @Override
            public void onDisconnected() {
                runOnUiThread(() -> {
                    statusText.setText("状态: 连接断开");
                    Toast.makeText(CallActivity.this, "与服务器断开连接", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    statusText.setText("状态: 连接错误");
                    Toast.makeText(CallActivity.this, "连接失败: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void sendLoginMessage() {
        SignalMessage message = new SignalMessage("login", null, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("username", username);
        data.put("displayName", displayName);
        data.put("deviceType", "ANDROID");
        message.setData(data);
        signalingClient.send(message);
    }

    private void handleLoginSuccess(SignalMessage message) {
        Log.d(TAG, "登录成功");
        runOnUiThread(() -> {
            statusText.setText("状态: 在线");
            Toast.makeText(this, "已上线，等待呼叫", Toast.LENGTH_SHORT).show();
        });
    }

    private void handleOnlineUsers(SignalMessage message) {
        try {
            Map<String, Object> data = message.getData();
            if (data != null && data.containsKey("users")) {
                List<?> usersList = (List<?>) data.get("users");
                List<OnlineUser> onlineUsers = new ArrayList<>();

                for (Object obj : usersList) {
                    if (obj instanceof Map) {
                        Map<?, ?> userMap = (Map<?, ?>) obj;
                        String uid = (String) userMap.get("userId");

                        // 不显示自己
                        if (!userId.equals(uid)) {
                            OnlineUser user = new OnlineUser();
                            user.setUserId(uid);
                            user.setUsername((String) userMap.get("username"));
                            user.setDisplayName((String) userMap.get("displayName"));
                            user.setDeviceType((String) userMap.get("deviceType"));
                            user.setCallStatus((String) userMap.get("callStatus"));
                            onlineUsers.add(user);
                        }
                    }
                }

                runOnUiThread(() -> {
                    Log.d(TAG, "更新在线用户列表: " + onlineUsers.size() + " 个用户");
                    userAdapter.setUsers(onlineUsers);
                });
            }
        } catch (Exception e) {
            Log.e(TAG, "解析在线用户列表失败", e);
        }
    }

    private void onCallUserClicked(OnlineUser user) {
        Log.d(TAG, "呼叫用户: " + user.getDisplayName());

        currentCallUserId = user.getUserId();
        // 🔧 修复：使用统一的 roomId 格式，确保与 Web 端一致
        currentRoomId = "room_" + userId + "_" + user.getUserId();
        Log.d(TAG, "📝 创建房间: " + currentRoomId);

        // 发送呼叫消息（匹配后端格式）
        SignalMessage callMessage = new SignalMessage("call", null, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("from", userId);
        data.put("to", user.getUserId());
        data.put("callerName", displayName);
        data.put("roomId", currentRoomId);
        callMessage.setData(data);

        signalingClient.send(callMessage);

        runOnUiThread(() -> {
            statusText.setText("状态: 正在呼叫 " + user.getDisplayName() + "...");
            Toast.makeText(this, "正在呼叫 " + user.getDisplayName(), Toast.LENGTH_SHORT).show();
        });
    }

    private void handleIncomingCall(SignalMessage message) {
        try {
            Map<String, Object> data = message.getData();
            String fromUserId = (String) data.get("from");
            String fromDisplayName = (String) data.get("callerName");
            String roomId = (String) data.get("roomId");

            Log.d(TAG, "收到来电: " + fromDisplayName);

            runOnUiThread(() -> {
                // 🔧 如果已有来电对话框，先关闭旧的
                if (incomingCallDialog != null && incomingCallDialog.isShowing()) {
                    incomingCallDialog.dismiss();
                }

                // 🔧 创建新的来电对话框并保存引用（美化版）
                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle("📞 来电")
                        .setMessage(fromDisplayName + " 正在呼叫您")
                        .setPositiveButton("接听", (dialog, which) -> {
                            incomingCallDialog = null;  // 清除引用
                            acceptCall(fromUserId, roomId);
                        })
                        .setNegativeButton("拒绝", (dialog, which) -> {
                            incomingCallDialog = null;  // 清除引用
                            rejectCall(fromUserId);
                        })
                        .setCancelable(false)
                        .setOnDismissListener(dialog -> {
                            incomingCallDialog = null;  // 对话框关闭时清除引用
                        });
                
                // 创建并显示对话框
                incomingCallDialog = builder.create();
                incomingCallDialog.show();
                
                // 自定义标题样式
                TextView titleView = incomingCallDialog.findViewById(android.R.id.title);
                if (titleView != null) {
                    titleView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 18); // 适配小屏
                    titleView.setTextColor(android.graphics.Color.parseColor("#4CAF50")); // 绿色标题（接听的颜色）
                    titleView.setTypeface(null, android.graphics.Typeface.BOLD); // 粗体
                    titleView.setPadding(dpToPx(24), dpToPx(20), dpToPx(24), dpToPx(10));
                }
                
                // 自定义消息内容样式
                TextView messageView = incomingCallDialog.findViewById(android.R.id.message);
                if (messageView != null) {
                    messageView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14); // 适配小屏
                    messageView.setTextColor(android.graphics.Color.parseColor("#FFFFFF")); // 白色文字
                    messageView.setLineSpacing(dpToPx(4), 1.0f); // 行间距
                    messageView.setPadding(dpToPx(24), dpToPx(10), dpToPx(24), dpToPx(20));
                    messageView.setGravity(android.view.Gravity.CENTER); // 文字居中
                }
                
                // 自定义接听按钮样式（绿色，更醒目）
                android.widget.Button positiveButton = incomingCallDialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (positiveButton != null) {
                    positiveButton.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15); // 适配小屏
                    positiveButton.setTextColor(android.graphics.Color.parseColor("#4CAF50")); // 绿色按钮文字
                    positiveButton.setTypeface(null, android.graphics.Typeface.BOLD); // 粗体
                    positiveButton.setPadding(dpToPx(30), dpToPx(15), dpToPx(30), dpToPx(15));
                    positiveButton.setAllCaps(false); // 不自动转换为大写
                }
                
                // 自定义拒绝按钮样式（红色，表示拒绝）
                android.widget.Button negativeButton = incomingCallDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                if (negativeButton != null) {
                    negativeButton.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 15); // 适配小屏
                    negativeButton.setTextColor(android.graphics.Color.parseColor("#F44336")); // 红色按钮文字
                    negativeButton.setTypeface(null, android.graphics.Typeface.BOLD); // 粗体
                    negativeButton.setPadding(dpToPx(30), dpToPx(15), dpToPx(30), dpToPx(15));
                    negativeButton.setAllCaps(false); // 不自动转换为大写
                }
                
                // 设置对话框背景
                if (incomingCallDialog.getWindow() != null) {
                    incomingCallDialog.getWindow().setBackgroundDrawableResource(android.R.drawable.dialog_holo_dark_frame);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "处理来电失败", e);
        }
    }
    
    /**
     * dp转px工具方法
     */
    private int dpToPx(int dp) {
        return (int) android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    private void acceptCall(String fromUserId, String roomId) {
        // 🔧 先清理旧的PeerConnection（防止多次呼叫时资源累积）
        if (peerConnection != null) {
            Log.w(TAG, "⚠️ 发现旧的PeerConnection，先关闭并清理");
            peerConnection.close();
            peerConnection = null;
            Log.d(TAG, "✅ 旧的PeerConnection已关闭");
        }

        // 🔧 清理旧的远程视频视图
        if (remoteVideoView != null) {
            remoteVideoView.release();
            remoteVideoView.clearImage();
            Log.d(TAG, "✅ 旧的远程视频视图已清除");
        }

        // 🔧 清除旧的标注（接听新来电前清除之前的标注）
        if (annotationOverlay != null) {
            annotationOverlay.clear();
            Log.d(TAG, "✅ 旧的标注已清除");
        }

        currentCallUserId = fromUserId;
        currentRoomId = roomId;
        isCallInitiator = false;  // 🔧 Android是接听方，不是发起方
        // 发送接听消息（匹配后端格式）
        SignalMessage answerMessage = new SignalMessage("call_answer", null, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("from", userId);
        data.put("to", fromUserId);
        data.put("roomId", roomId);
        answerMessage.setData(data);
        signalingClient.send(answerMessage);
        // 切换到视频界面
        showVideoCall();
        if (localVideoTrack == null || localAudioTrack == null) {
            Log.w(TAG, "⚠️ 本地轨道未初始化，重新启动本地视频");
            startLocalVideo();
            // 延迟一下确保轨道完全初始化
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Log.d(TAG, "延迟后创建PeerConnection");
                createPeerConnection();
            }, 500);
        } else {
            // 创建PeerConnection，等待Web的offer（因为Web是呼叫发起方）
            createPeerConnection();
        }

        Log.d(TAG, "等待Web发送offer...");
        // 作为接听方，等待Web发送offer，然后在handleOffer中回复answer
    }

    // 🔧 创建PeerConnection但不添加本地轨道（用于接听方）
    private void createPeerConnectionWithoutTracks() {
        if (peerConnection != null) {
            Log.d(TAG, "PeerConnection已存在");
            return;
        }
        try {
            // 创建ICE服务器配置
            List<PeerConnection.IceServer> iceServers = new ArrayList<>();
            iceServers.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
            iceServers.add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer());
            // 添加 TURN 服务器以支持跨网段连接
            iceServers.add(PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
                    .setUsername("openrelayproject")
                    .setPassword("openrelayproject")
                    .createIceServer());
            iceServers.add(PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
                    .setUsername("openrelayproject")
                    .setPassword("openrelayproject")
                    .createIceServer());

            Log.d(TAG, "🌐 ICE服务器配置: " + iceServers.size() + " 个服务器");
            // 创建PeerConnection配置
            PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
            rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
            rtcConfig.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE;
            rtcConfig.bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE;
            rtcConfig.rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE;
            rtcConfig.iceTransportsType = PeerConnection.IceTransportsType.ALL;
            Log.d(TAG, "📋 SDP Semantics: " + rtcConfig.sdpSemantics);
            Log.d(TAG, "📋 ICE收集策略: " + rtcConfig.continualGatheringPolicy);
            Log.d(TAG, "📋 Bundle策略: " + rtcConfig.bundlePolicy);
            // 创建PeerConnection
            peerConnection = factory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {
                private int iceCandidateCount = 0;
                @Override public void onAddStream(MediaStream mediaStream) {
                    Log.d(TAG, "✅ 收到远程流");
                }
                @Override public void onTrack(RtpTransceiver transceiver) {
                    MediaStreamTrack track = transceiver.getReceiver().track();
                    if (track != null) {
                        Log.d(TAG, "✅ 收到远程Track: " + track.kind() + ", ID: " + track.id());
                        if (track.kind().equals("video")) {
                            VideoTrack videoTrack = (VideoTrack) track;
                            runOnUiThread(() -> {
                                Log.d(TAG, "🎥 绑定远程视频轨道到SurfaceView");
                                videoTrack.addSink(remoteVideoView);
                                statusText.setText("状态: 视频通话中");
                            });
                        }
                    }
                }

                @Override public void onSignalingChange(PeerConnection.SignalingState signalingState) {
                    if (signalingState == PeerConnection.SignalingState.STABLE ||
                            signalingState == PeerConnection.SignalingState.HAVE_LOCAL_OFFER ||
                            signalingState == PeerConnection.SignalingState.HAVE_REMOTE_OFFER) {
                        Log.d(TAG, "📡 信令状态: " + signalingState);
                    }
                }
                @Override public void onIceConnectionChange(PeerConnection.IceConnectionState iceConnectionState) {
                    Log.d(TAG, "🔌 ICE连接状态: " + iceConnectionState);
                    runOnUiThread(() -> {
                        statusText.setText("ICE状态: " + iceConnectionState);
                    });

                    if (iceConnectionState == PeerConnection.IceConnectionState.CONNECTED) {
                        Log.d(TAG, "✅✅✅ ICE连接成功！！！");
                    } else if (iceConnectionState == PeerConnection.IceConnectionState.FAILED) {
                        Log.e(TAG, "❌❌❌ ICE连接失败！！！");
                    } else if (iceConnectionState == PeerConnection.IceConnectionState.DISCONNECTED) {
                        Log.w(TAG, "⚠️ ICE连接断开");
                    }
                }
                @Override public void onIceConnectionReceivingChange(boolean b) {}
                @Override public void onIceGatheringChange(PeerConnection.IceGatheringState iceGatheringState) {
                    Log.d(TAG, "📊 ICE收集: " + iceGatheringState);
                }
                @Override public void onIceCandidate(IceCandidate iceCandidate) {
                    iceCandidateCount++;

                    // 获取候选类型
                    String candidateStr = iceCandidate.sdp;
                    String candidateType = "unknown";
                    if (candidateStr.contains("typ host")) candidateType = "host";
                    else if (candidateStr.contains("typ srflx")) candidateType = "srflx";
                    else if (candidateStr.contains("typ relay")) candidateType = "relay";

                    // 详细记录前10个候选和每10个的总数
                    if (iceCandidateCount <= 10) {
                        Log.d(TAG, "📤 ICE #" + iceCandidateCount + " [" + candidateType + "]: " +
                                iceCandidate.sdp.substring(0, Math.min(60, iceCandidate.sdp.length())));
                    } else if (iceCandidateCount % 10 == 0) {
                        Log.d(TAG, "📤 已生成 " + iceCandidateCount + " 个ICE候选");
                    }

                    sendIceCandidate(iceCandidate);
                }
                @Override public void onIceCandidatesRemoved(IceCandidate[] iceCandidates) {}
                @Override public void onRemoveStream(MediaStream mediaStream) {}
                @Override public void onDataChannel(DataChannel dataChannel) {}
                @Override public void onRenegotiationNeeded() {
                    Log.w(TAG, "⚠️ 需要重新协商（这不应该频繁发生）");
                }
                @Override public void onAddTrack(RtpReceiver rtpReceiver, MediaStream[] mediaStreams) {}

                @Override public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                    Log.d(TAG, "🔗 PeerConnection状态: " + newState);
                    if (newState == PeerConnection.PeerConnectionState.CONNECTED) {
                        Log.d(TAG, "✅✅✅ PeerConnection连接成功！！！");
                    } else if (newState == PeerConnection.PeerConnectionState.FAILED) {
                        Log.e(TAG, "❌❌❌ PeerConnection连接失败！！！");
                    } else if (newState == PeerConnection.PeerConnectionState.DISCONNECTED) {
                        Log.w(TAG, "⚠️ PeerConnection连接断开");
                    }
                }
            });

            Log.d(TAG, "✅ PeerConnection已创建（接听方，等待Offer后添加本地轨道）");

        } catch (Exception e) {
            Log.e(TAG, "❌ 创建PeerConnection失败", e);
        }
    }

    private void rejectCall(String fromUserId) {
        Log.d(TAG, "拒绝来电");
        SignalMessage rejectMessage = new SignalMessage("call_reject", null, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("from", userId);
        data.put("to", fromUserId);
        data.put("reason", "rejected");
        rejectMessage.setData(data);

        signalingClient.send(rejectMessage);
    }

    private void handleCallAnswer(SignalMessage message) {
        // 🔧 先清理旧的PeerConnection（防止多次呼叫时资源累积）
        if (peerConnection != null) {
            Log.w(TAG, "⚠️ 发现旧的PeerConnection，先关闭并清理");
            peerConnection.close();
            peerConnection = null;
            Log.d(TAG, "✅ 旧的PeerConnection已关闭");
        }
        // 🔧 清理旧的远程视频视图
        if (remoteVideoView != null) {
            remoteVideoView.release();
            remoteVideoView.clearImage();
            Log.d(TAG, "✅ 旧的远程视频视图已清除");
        }
        // 🔧 清除旧的标注（对方接听后清除之前的标注）
        if (annotationOverlay != null) {
            annotationOverlay.clear();
            Log.d(TAG, "✅ 旧的标注已清除");
        }
        isCallInitiator = true;  // 🔧 Android是呼叫发起方
        runOnUiThread(() -> {
            statusText.setText("状态: 对方已接听，建立连接...");
            showVideoCall();
            if (localVideoTrack == null || localAudioTrack == null) {
                Log.w(TAG, "⚠️ 本地轨道未初始化，先启动本地视频");
                startLocalVideo();
                // 延迟一下确保轨道完全初始化
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Log.d(TAG, "延迟后创建PeerConnection（本地轨道应已初始化）");
                    createPeerConnection();
                }, 500);
            } else {
                // 本地轨道已存在，直接创建PeerConnection
                Log.d(TAG, "✅ 本地轨道已存在，直接创建PeerConnection");
                createPeerConnection();
            }
        });
    }

    private void handleCallReject(SignalMessage message) {
        Log.d(TAG, "对方拒绝了通话");
        runOnUiThread(() -> {
            statusText.setText("状态: 在线");
            Toast.makeText(this, "对方拒绝了通话", Toast.LENGTH_SHORT).show();
            currentCallUserId = null;
            currentRoomId = null;
        });
    }

    private void handlePeerReady(SignalMessage message) {
        // 🔧 检查是否是重新连接（Web端页面刷新）
        Map<String, Object> data = message.getData();
        boolean isReconnect = data != null && data.containsKey("reconnect") &&
                Boolean.TRUE.equals(data.get("reconnect"));
        if (isReconnect) {
            Log.d(TAG, "🔄 检测到Web端重新连接（页面刷新），准备重新协商");
            // 确保当前在通话中
            if (currentCallUserId == null || !isInCall) {
                Log.w(TAG, "⚠️ 当前不在通话中，忽略peer_ready消息");
                return;
            }
            // 🔧 清理旧的PeerConnection（如果存在）
            if (peerConnection != null) {
                Log.w(TAG, "⚠️ 发现旧的PeerConnection，先关闭并清理");
                peerConnection.close();
                peerConnection = null;
                Log.d(TAG, "✅ 旧的PeerConnection已关闭");
            }
            // 🔧 清理旧的远程视频视图
            if (remoteVideoView != null) {
                remoteVideoView.release();
                remoteVideoView.clearImage();
                Log.d(TAG, "✅ 旧的远程视频视图已清除");
            }
            // 🔧 清除旧的标注
            if (annotationOverlay != null) {
                annotationOverlay.clear();
                Log.d(TAG, "✅ 旧的标注已清除");
            }
            // 🔧 确保本地轨道已初始化
            if (localVideoTrack == null || localAudioTrack == null) {
                Log.w(TAG, "⚠️ 本地轨道未初始化，先启动本地视频");
                startLocalVideo();
                // 延迟一下确保轨道完全初始化
                mainHandler.postDelayed(() -> {
                    Log.d(TAG, "延迟后创建PeerConnection（本地轨道应已初始化）");
                    handlePeerReadyReconnect();
                }, 800);
            } else {
                // 本地轨道已存在，直接处理重新连接
                handlePeerReadyReconnect();
            }
        } else {
            // 正常的peer_ready消息（非重新连接）
            Log.d(TAG, "📋 isCallInitiator: " + isCallInitiator);
            // 🔧 只有当Android是呼叫发起方时才发送offer
            // 如果Android是接听方，peer_ready只是通知Android准备接收offer，不应该发送offer
            if (isCallInitiator) {
                // Android是呼叫发起方，发送offer
                if (peerConnection != null && currentCallUserId != null) {
                    Log.d(TAG, "⏳ 等待1.5秒确保对方WebSocket连接稳定...");
                    mainHandler.postDelayed(() -> {
                        Log.d(TAG, "✅ 等待完成，发送Offer给Web端");
                        createOffer();
                    }, 1500);  // 延迟1.5秒
                } else {
                    Log.w(TAG, "PeerConnection未准备好或没有通话对象");
                }
            } else {
                // Android是接听方，peer_ready只是通知Android准备接收offer
                Log.d(TAG, "✅ Android是接听方，peer_ready消息已收到，等待Web发送offer...");
            }
        }
    }

    // 🔧 处理重新连接时的peer_ready消息
    private void handlePeerReadyReconnect() {
        runOnUiThread(() -> {
            statusText.setText("状态: 对方重新连接，恢复通话...");
            // 重新创建PeerConnection
            Log.d(TAG, "🔧 重新创建PeerConnection...");
            createPeerConnection();
            // 根据角色决定下一步操作
            if (isCallInitiator) {
                // Android是呼叫发起方，等待一下确保PeerConnection就绪后发送offer
                Log.d(TAG, "⏳ Android是发起方，等待1.5秒后发送Offer...");
                mainHandler.postDelayed(() -> {
                    if (peerConnection != null && currentCallUserId != null) {
                        Log.d(TAG, "✅ 发送Offer给重新连接的Web端");
                        createOffer();
                    } else {
                        Log.w(TAG, "⚠️ PeerConnection未准备好，无法发送Offer");
                    }
                }, 1500);
            } else {
                // Android是接听方，等待Web端发送offer
                Log.d(TAG, "✅ Android是接听方，等待Web端发送Offer...");
            }
        });
    }

    @Override
    public void onBackPressed() {
        hangup();
        super.onBackPressed();
    }

    private void hangup() {
        Log.d(TAG, "挂断通话");
        if (currentCallUserId != null) {
            SignalMessage hangupMessage = new SignalMessage("hangup", null, userId);
            Map<String, Object> data = new HashMap<>();
            data.put("from", userId);
            data.put("to", currentCallUserId);
            hangupMessage.setData(data);
            signalingClient.send(hangupMessage);
        }
        endCall();
    }

    private void handleHangup(SignalMessage message) {
        Log.d(TAG, "对方挂断了通话");
        runOnUiThread(() -> {
            // 🔧 如果正在显示来电对话框，先关闭它
            if (incomingCallDialog != null && incomingCallDialog.isShowing()) {
                Log.d(TAG, "对方挂断，关闭来电对话框");
                incomingCallDialog.dismiss();
                incomingCallDialog = null;
            }

            Toast.makeText(this, "通话已结束", Toast.LENGTH_SHORT).show();
            endCall();
        });
    }

    private void endCall() {
        runOnUiThread(() -> {
            Log.d(TAG, "结束通话，清理所有资源");

            // 🔧 关闭可能正在显示的电对话框
            if (incomingCallDialog != null && incomingCallDialog.isShowing()) {
                Log.d(TAG, "结束通话，关闭来电对话框");
                incomingCallDialog.dismiss();
                incomingCallDialog = null;
            }

            isInCall = false;
            isCallInitiator = false;  // 重置发起方标志
            currentCallUserId = null;
            currentRoomId = null;
            // 关闭PeerConnection
            if (peerConnection != null) {
                peerConnection.close();
                peerConnection = null;
                Log.d(TAG, "✅ PeerConnection已关闭");
            }
            // 停止本地视频轨道
            if (localVideoTrack != null) {
                localVideoTrack.dispose();
                localVideoTrack = null;
                Log.d(TAG, "✅ 本地视频轨道已释放");
            }
            // 停止本地音频轨道
            if (localAudioTrack != null) {
                localAudioTrack.dispose();
                localAudioTrack = null;
                Log.d(TAG, "✅ 本地音频轨道已释放");
            }
            // 停止视频采集
            if (videoCapturer != null) {
                try {
                    videoCapturer.stopCapture();
                    videoCapturer.dispose();
                    videoCapturer = null;
                    Log.d(TAG, "✅ 视频采集器已释放");
                } catch (Exception e) {
                    Log.e(TAG, "释放视频采集器失败", e);
                }
            }
            // 清除远程视频视图
            if (remoteVideoView != null) {
                remoteVideoView.release();
                remoteVideoView.clearImage();
                Log.d(TAG, "✅ 远程视频视图已清除");
            }
            // 🔧 清除标注层
            if (annotationOverlay != null) {
                annotationOverlay.clear();
                Log.d(TAG, "✅ 标注已清除");
            }
            // 🔧 清除 AI 识别框叠加层并取消超时任务
            mainHandler.removeCallbacks(aiBoxClearRunnable);
            if (aiBoxOverlay != null) {
                aiBoxOverlay.clear();
                Log.d(TAG, "✅ AI 识别框已清除");
            }
            // 重置状态并显示用户列表
            statusText.setText("状态: 在线");
            showUserList();
            Log.d(TAG, "✅ 通话已完全结束，已返回用户列表");
        });
    }

    private void createPeerConnection() {
        // 🔧 确保旧的PeerConnection已关闭（防止重复创建）
        if (peerConnection != null) {
            Log.w(TAG, "⚠️ PeerConnection已存在，先关闭旧的");
            peerConnection.close();
            peerConnection = null;
            // 等待一下确保完全关闭
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            Log.d(TAG, "✅ 旧的PeerConnection已关闭");
        }
        // 🔧 在主线程上创建（WebRTC的PeerConnection是线程安全的）
        try {
            List<PeerConnection.IceServer> iceServers = new ArrayList<>();
            iceServers.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
            iceServers.add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer());
            // 添加 TURN 服务器以支持跨网段连接
            iceServers.add(PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
                    .setUsername("openrelayproject")
                    .setPassword("openrelayproject")
                    .createIceServer());
            iceServers.add(PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
                    .setUsername("openrelayproject")
                    .setPassword("openrelayproject")
                    .createIceServer());
            PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
            // 🔧 关键配置：使用 Unified Plan（现代 WebRTC 标准）
            rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
            // 🔧 修复：改为 GATHER_ONCE 避免日志疯狂刷新和连接不稳定
            rtcConfig.continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE;
            rtcConfig.bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE;
            rtcConfig.rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE;
            // 🔧 允许所有类型的ICE候选（host/srflx/relay），让WebRTC自动选择最优路径
            // rtcConfig.iceTransportsType = PeerConnection.IceTransportsType.ALL; // 默认值
            peerConnection = factory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {
                private int iceCandidateCount = 0;
                private long lastIceCandidateTime = 0;
                @Override
                public void onIceCandidate(IceCandidate iceCandidate) {
                    iceCandidateCount++;
                    long now = System.currentTimeMillis();
                    // 🔧 提取候选类型（host/srflx/relay）
                    String candidateType = "unknown";
                    if (iceCandidate.sdp.contains("typ host")) candidateType = "host";
                    else if (iceCandidate.sdp.contains("typ srflx")) candidateType = "srflx";
                    else if (iceCandidate.sdp.contains("typ relay")) candidateType = "relay";
                    // 🔧 详细记录前10个候选和每10个的总数
                    if (iceCandidateCount <= 10) {
                        Log.d(TAG, "📤 ICE #" + iceCandidateCount + " [" + candidateType + "]: " +
                                iceCandidate.sdp.substring(0, Math.min(60, iceCandidate.sdp.length())));
                    } else if (iceCandidateCount % 10 == 0) {
                        Log.d(TAG, "📤 已生成 " + iceCandidateCount + " 个ICE候选");
                    }
                    sendIceCandidate(iceCandidate);
                }

                @Override
                public void onAddStream(MediaStream mediaStream) {
                    Log.d(TAG, "✅ 收到远程流");
                }

                @Override
                public void onTrack(RtpTransceiver transceiver) {
                    MediaStreamTrack track = transceiver.getReceiver().track();
                    if (track != null) {
                        Log.d(TAG, "✅ 收到远程Track: " + track.kind() + ", ID: " + track.id());
                        if (track.kind().equals("video")) {
                            VideoTrack remoteVideoTrack = (VideoTrack) track;
                            runOnUiThread(() -> {
                                Log.d(TAG, "🎥 绑定远程视频轨道到SurfaceView");
                                remoteVideoTrack.addSink(remoteVideoView);
                                statusText.setText("状态: 视频通话中");
                            });
                        }
                    }
                }

                @Override public void onSignalingChange(PeerConnection.SignalingState signalingState) {
                    // 只记录重要状态变化
                    if (signalingState == PeerConnection.SignalingState.STABLE ||
                            signalingState == PeerConnection.SignalingState.HAVE_LOCAL_OFFER ||
                            signalingState == PeerConnection.SignalingState.HAVE_REMOTE_OFFER) {
                        Log.d(TAG, "📡 信令状态: " + signalingState);
                    }
                }
                @Override public void onIceConnectionChange(PeerConnection.IceConnectionState iceConnectionState) {
                    Log.d(TAG, "🔌 ICE连接状态: " + iceConnectionState);
                    runOnUiThread(() -> {
                        statusText.setText("ICE状态: " + iceConnectionState);
                    });
                    if (iceConnectionState == PeerConnection.IceConnectionState.CONNECTED) {
                        Log.d(TAG, "✅✅✅ ICE连接成功！！！");
                    } else if (iceConnectionState == PeerConnection.IceConnectionState.FAILED) {
                        Log.e(TAG, "❌❌❌ ICE连接失败！！！");
                    } else if (iceConnectionState == PeerConnection.IceConnectionState.DISCONNECTED) {
                        Log.w(TAG, "⚠️ ICE连接断开");
                    }
                }
                @Override public void onIceConnectionReceivingChange(boolean b) {}
                @Override public void onIceGatheringChange(PeerConnection.IceGatheringState iceGatheringState) {
                    Log.d(TAG, "📊 ICE收集: " + iceGatheringState);
                }
                @Override public void onIceCandidatesRemoved(IceCandidate[] iceCandidates) {}
                @Override public void onRemoveStream(MediaStream mediaStream) {}
                @Override public void onDataChannel(DataChannel dataChannel) {}
                @Override public void onRenegotiationNeeded() {
                    Log.w(TAG, "⚠️ 需要重新协商（这不应该频繁发生）");
                }
                @Override public void onAddTrack(RtpReceiver rtpReceiver, MediaStream[] mediaStreams) {}

                @Override public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                    Log.d(TAG, "🔗 PeerConnection状态: " + newState);
                    if (newState == PeerConnection.PeerConnectionState.CONNECTED) {
                        Log.d(TAG, "✅✅✅ PeerConnection连接成功！！！");
                    } else if (newState == PeerConnection.PeerConnectionState.FAILED) {
                        Log.e(TAG, "❌❌❌ PeerConnection连接失败！！！");
                    } else if (newState == PeerConnection.PeerConnectionState.DISCONNECTED) {
                        Log.w(TAG, "⚠️ PeerConnection连接断开");
                    }
                }
            });

            if (localVideoTrack == null || localAudioTrack == null) {
                Log.w(TAG, "⚠️ 本地轨道未初始化，尝试启动本地视频并延迟创建PeerConnection");

                // 如果轨道不存在，尝试启动本地视频
                startLocalVideo();
                // 延迟创建PeerConnection，等待轨道初始化完成
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    // 再次检查轨道状态
                    if (localVideoTrack != null && localAudioTrack != null) {
                        Log.d(TAG, "✅ 延迟后本地轨道已初始化，继续创建PeerConnection");
                        // 重新创建PeerConnection（需要先关闭当前的）
                        if (peerConnection != null) {
                            peerConnection.close();
                            peerConnection = null;
                        }
                        // 递归调用自己（但只重试一次）
                        createPeerConnection();
                    } else {
                        statusText.setText("错误: 无法启动摄像头");
                    }
                }, 800);  // 增加延迟时间到800ms

                return;
            }
            // 🔧 关键修复：使用 addTransceiver 代替 addTrack（Unified Plan 标准方式）
            Log.d(TAG, "使用 addTransceiver 添加视频轨道");
            RtpTransceiver videoTransceiver = peerConnection.addTransceiver(
                    localVideoTrack,
                    new RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.SEND_RECV)
            );
            // 🔧 明确设置方向为SEND_RECV（双向）
            videoTransceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.SEND_RECV);
            Log.d(TAG, "  ✅ 视频Transceiver方向: " + videoTransceiver.getDirection());
            RtpTransceiver audioTransceiver = peerConnection.addTransceiver(
                    localAudioTrack,
                    new RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.SEND_RECV)
            );
            // 🔧 明确设置方向为SEND_RECV（双向）
            audioTransceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.SEND_RECV);
            Log.d(TAG, "  ✅ 音频Transceiver方向: " + audioTransceiver.getDirection());
            isInCall = true;

        } catch (Exception e) {
            Log.e(TAG, "❌ 创建PeerConnection失败", e);
        }
    }

    private void createOffer() {
        if (peerConnection == null) {
            Log.e(TAG, "❌ PeerConnection为空，无法创建Offer");
            return;
        }
        Log.d(TAG, "🔧 开始创建Offer...");
        new Thread(() -> {
            try {
                MediaConstraints constraints = new MediaConstraints();
                constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
                constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"));

                peerConnection.createOffer(new SdpObserver() {
                    @Override
                    public void onCreateSuccess(SessionDescription sessionDescription) {
                        Log.d(TAG, "✅ Offer创建成功，SDP类型: " + sessionDescription.type);

                        peerConnection.setLocalDescription(new SdpObserver() {
                            @Override public void onCreateSuccess(SessionDescription sessionDescription) {}

                            @Override public void onSetSuccess() {
                                Log.d(TAG, "✅ LocalDescription设置成功");
                                sendOffer(sessionDescription);
                            }

                            @Override public void onCreateFailure(String s) {
                                Log.e(TAG, "❌ setLocalDescription onCreateFailure: " + s);
                            }

                            @Override public void onSetFailure(String s) {
                                Log.e(TAG, "❌ setLocalDescription失败: " + s);
                            }
                        }, sessionDescription);
                    }

                    @Override public void onSetSuccess() {}

                    @Override public void onCreateFailure(String s) {
                        Log.e(TAG, "❌ Offer创建失败: " + s);
                        runOnUiThread(() -> {
                            Toast.makeText(CallActivity.this, "创建Offer失败: " + s, Toast.LENGTH_LONG).show();
                        });
                    }

                    @Override public void onSetFailure(String s) {
                        Log.e(TAG, "❌ Offer setFailure: " + s);
                    }
                }, constraints);

            } catch (Exception e) {
                Log.e(TAG, "❌ createOffer异常", e);
            }
        }).start();
    }

    private void sendOffer(SessionDescription sdp) {
        SignalMessage message = new SignalMessage("offer", currentRoomId, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("type", sdp.type.canonicalForm());
        data.put("sdp", sdp.description);
        data.put("toUserId", currentCallUserId);  // 添加目标用户ID
        message.setData(data);

        signalingClient.send(message);
        Log.d(TAG, "Offer已发送给: " + currentCallUserId);
    }

    private void handleOffer(SignalMessage message) {
        new Thread(() -> {
            try {
                // 🔧 确保旧的PeerConnection已关闭（防止多次接听时资源累积）
                if (peerConnection != null) {
                    Log.w(TAG, "⚠️ 发现旧的PeerConnection，先关闭");
                    peerConnection.close();
                    peerConnection = null;
                    Thread.sleep(200);  // 等待关闭完成
                    Log.d(TAG, "✅ 旧的PeerConnection已关闭");
                }
                // 🔧 关键修复：接听方不预先创建Transceiver，而是让setRemoteDescription自动创建
                Log.d(TAG, "创建空的PeerConnection（不添加Transceiver）");
                createPeerConnectionWithoutTracks();  // 使用不添加轨道的版本
                Thread.sleep(500);
                Map<String, Object> data = message.getData();
                String sdpStr = (String) data.get("sdp");
                SessionDescription sdp = new SessionDescription(SessionDescription.Type.OFFER, sdpStr);
                peerConnection.setRemoteDescription(new SdpObserver() {
                    @Override public void onCreateSuccess(SessionDescription sessionDescription) {}
                    @Override public void onSetSuccess() {
                        for (RtpTransceiver transceiver : peerConnection.getTransceivers()) {
                            Log.d(TAG, "  Transceiver[" + transceiver.getMediaType() + "] 初始方向: " + transceiver.getDirection());
                            // 根据媒体类型添加本地轨道
                            if (transceiver.getMediaType() == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO && localVideoTrack != null) {
                                RtpSender sender = transceiver.getSender();
                                sender.setTrack(localVideoTrack, false);
                                Log.d(TAG, "  ✅ 视频轨道已添加");
                            } else if (transceiver.getMediaType() == MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO && localAudioTrack != null) {
                                RtpSender sender = transceiver.getSender();
                                sender.setTrack(localAudioTrack, false);
                                Log.d(TAG, "  ✅ 音频轨道已添加");
                            }
                            // 最后设置为SEND_RECV
                            transceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.SEND_RECV);
                            Log.d(TAG, "  ✅ 方向已设置为: SEND_RECV");
                        }
                        Log.d(TAG, "最终Transceiver状态:");
                        for (RtpTransceiver transceiver : peerConnection.getTransceivers()) {
                            Log.d(TAG, "  - " + transceiver.getMediaType() + ": " + transceiver.getDirection());
                        }
                        createAnswer();
                    }
                    @Override public void onCreateFailure(String s) {}
                    @Override public void onSetFailure(String s) { Log.e(TAG, "设置RemoteDescription失败: " + s); }
                }, sdp);
            } catch (Exception e) {
                Log.e(TAG, "处理Offer失败", e);
            }
        }).start();
    }

    private void createAnswer() {
        MediaConstraints constraints = new MediaConstraints();
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"));
        peerConnection.createAnswer(new SdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sessionDescription) {
                Log.d(TAG, "Answer创建成功");
                peerConnection.setLocalDescription(new SdpObserver() {
                    @Override public void onCreateSuccess(SessionDescription sessionDescription) {}
                    @Override public void onSetSuccess() {
                        sendAnswer(sessionDescription);
                    }
                    @Override public void onCreateFailure(String s) {}
                    @Override public void onSetFailure(String s) {}
                }, sessionDescription);
            }

            @Override public void onSetSuccess() {}
            @Override public void onCreateFailure(String s) { Log.e(TAG, "Answer创建失败: " + s); }
            @Override public void onSetFailure(String s) {}
        }, constraints);
    }

    private void sendAnswer(SessionDescription sdp) {
        // 🔧 添加SDP调试日志
        Log.d(TAG, "========== Answer SDP 内容 ==========");
        String[] sdpLines = sdp.description.split("\n");
        boolean hasVideo = false;
        boolean hasAudio = false;
        for (String line : sdpLines) {
            if (line.startsWith("m=video")) {
                hasVideo = true;
                Log.d(TAG, "✅ SDP包含视频: " + line);
            }
            if (line.startsWith("m=audio")) {
                hasAudio = true;
                Log.d(TAG, "✅ SDP包含音频: " + line);
            }
            if (line.startsWith("a=sendrecv") || line.startsWith("a=sendonly") || line.startsWith("a=recvonly")) {
                Log.d(TAG, "📡 媒体方向: " + line);
            }
        }
        if (!hasVideo) Log.e(TAG, "❌❌❌ SDP不包含视频描述！");
        if (!hasAudio) Log.e(TAG, "❌❌❌ SDP不包含音频描述！");
        SignalMessage message = new SignalMessage("answer", currentRoomId, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("type", sdp.type.canonicalForm());
        data.put("sdp", sdp.description);
        data.put("toUserId", currentCallUserId);  // 添加目标用户ID
        message.setData(data);
        signalingClient.send(message);
        Log.d(TAG, "Answer已发送给: " + currentCallUserId);
    }

    private void handleAnswer(SignalMessage message) {
        Log.d(TAG, "收到Answer");
        new Thread(() -> {
            try {
                Map<String, Object> data = message.getData();
                String sdpStr = (String) data.get("sdp");
                SessionDescription sdp = new SessionDescription(SessionDescription.Type.ANSWER, sdpStr);
                peerConnection.setRemoteDescription(new SdpObserver() {
                    @Override public void onCreateSuccess(SessionDescription sessionDescription) {}
                    @Override public void onSetSuccess() { Log.d(TAG, "Answer设置成功"); }
                    @Override public void onCreateFailure(String s) {}
                    @Override public void onSetFailure(String s) { Log.e(TAG, "设置Answer失败: " + s); }
                }, sdp);
            } catch (Exception e) {
                Log.e(TAG, "处理Answer失败", e);
            }
        }).start();
    }

    private int totalCandidatesSent = 0;

    private void sendIceCandidate(IceCandidate candidate) {
        SignalMessage message = new SignalMessage("ice_candidate", currentRoomId, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("candidate", candidate.sdp);
        data.put("sdpMid", candidate.sdpMid);
        data.put("sdpMLineIndex", candidate.sdpMLineIndex);
        data.put("toUserId", currentCallUserId);  // 添加目标用户ID
        message.setData(data);
        signalingClient.send(message);
        totalCandidatesSent++;
        // 🔧 只记录总数，不每次都记录
        if (totalCandidatesSent <= 3 || totalCandidatesSent % 10 == 0) {
            Log.d(TAG, "📤 已发送 " + totalCandidatesSent + " 个ICE候选");
        }
    }

    private int totalCandidatesReceived = 0;

    private void handleIceCandidate(SignalMessage message) {
        try {
            Map<String, Object> data = message.getData();
            String candidateSdp = (String) data.get("candidate");
            String sdpMid = (String) data.get("sdpMid");
            int sdpMLineIndex = ((Number) data.get("sdpMLineIndex")).intValue();
            IceCandidate candidate = new IceCandidate(sdpMid, sdpMLineIndex, candidateSdp);
            if (peerConnection != null) {
                peerConnection.addIceCandidate(candidate);
                totalCandidatesReceived++;
                // 🔧 详细记录前10个候选和每10个的总数
                if (totalCandidatesReceived <= 10) {
                    Log.d(TAG, "📥 已接收 #" + totalCandidatesReceived + ": " +
                            candidateSdp.substring(0, Math.min(60, candidateSdp.length())));
                } else if (totalCandidatesReceived % 10 == 0) {
                    Log.d(TAG, "📥 已接收 " + totalCandidatesReceived + " 个ICE候选");
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "处理ICE Candidate失败", e);
        }
    }

    /**
     * 处理 Web 端回传的 AI 识别结果（第一期：只读消费，异常时静默丢弃）
     * 消息体的 JSON 反序列化已在 SignalingClient 的 WS 线程完成，此处只做字段转换；
     * 主线程仅执行“列表替换 + postInvalidate”。
     */
    private void handleAiDetection(SignalMessage message) {
        if (!AI_OVERLAY_ENABLED || aiBoxOverlay == null || message == null) {
            return;
        }

        try {
            Map<String, Object> data = message.getData();
            if (data == null) {
                return;
            }

            long seq = 0L;
            Object seqObj = data.get("seq");
            if (seqObj instanceof Number) {
                seq = ((Number) seqObj).longValue();
            }

            float frameW = toFloat(data.get("frameW"));
            float frameH = toFloat(data.get("frameH"));

            List<AiBoxOverlayView.AiObject> list = new ArrayList<>();
            Object objectsObj = data.get("objects");
            if (objectsObj instanceof List) {
                for (Object item : (List<?>) objectsObj) {
                    if (!(item instanceof Map)) {
                        continue;
                    }
                    Map<?, ?> obj = (Map<?, ?>) item;
                    float w = toFloat(obj.get("w"));
                    float h = toFloat(obj.get("h"));
                    if (!(w > 0f) || !(h > 0f)) {
                        continue;
                    }
                    Object nameObj = obj.get("name");
                    String name = nameObj instanceof String ? (String) nameObj : "";
                    int clsId = 0;
                    Object clsObj = obj.get("clsId");
                    if (clsObj instanceof Number) {
                        clsId = ((Number) clsObj).intValue();
                    }
                    list.add(new AiBoxOverlayView.AiObject(
                            clsId,
                            name,
                            toFloat(obj.get("conf")),
                            toFloat(obj.get("x")),
                            toFloat(obj.get("y")),
                            w,
                            h));
                    if (list.size() >= 20) {
                        break;
                    }
                }
            }

            final long finalSeq = seq;
            final float finalFrameW = frameW;
            final float finalFrameH = frameH;
            final List<AiBoxOverlayView.AiObject> finalList = list;

            Log.d(TAG, "🧠 收到 AI 结果 seq=" + seq + " objects=" + list.size()
                    + " frame=" + frameW + "x" + frameH
                    + " overlay=" + aiBoxOverlay.getWidth() + "x" + aiBoxOverlay.getHeight()
                    + " vis=" + aiBoxOverlay.getVisibility());

            runOnUiThread(() -> {
                // 主线程兜底：绘制/刷新异常只跳过本帧，不影响通话
                try {
                    if (!AI_OVERLAY_ENABLED || aiBoxOverlay == null) {
                        return;
                    }
                    if (aiBoxOverlay.update(finalSeq, finalFrameW, finalFrameH, finalList)) {
                        mainHandler.removeCallbacks(aiBoxClearRunnable);
                        mainHandler.postDelayed(aiBoxClearRunnable, AI_BOX_TIMEOUT_MS);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "❌ AI 识别框更新失败，已跳过本帧", e);
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "❌ AI 识别结果解析失败，已丢弃本次结果", e);
        }
    }

    private static float toFloat(Object value) {
        return value instanceof Number ? ((Number) value).floatValue() : Float.NaN;
    }

    private void handleAnnotation(SignalMessage message) {
        // 复用 annotation 通道承载 AI 识别结果（后端只转发白名单类型），按 action 分流，
        // 既有标注 action 的处理逻辑完全不变
        Map<String, Object> rawData = message != null ? message.getData() : null;
        if (rawData != null && AI_OVERLAY_ENABLED && AI_ACTION.equals(rawData.get("action"))) {
            // 异常隔离：AI 结果任何异常都只丢弃本次，不影响人工标注与通话
            try {
                handleAiDetection(message);
            } catch (Exception e) {
                Log.e(TAG, "❌ AI 识别结果处理失败，已丢弃本次结果", e);
            }
            return;
        }
        Log.d(TAG, "消息类型: " + message.getType());
        Log.d(TAG, "发送者: " + message.getSenderId());
        Log.d(TAG, "房间ID: " + message.getRoomId());
        Log.d(TAG, "目标ID: " + message.getTargetId());
        try {
            // 🔧 获取消息的data字段（包含标注数据）
            Object dataObj = message.getData();
            Log.d(TAG, "data对象类型: " + (dataObj != null ? dataObj.getClass().getName() : "NULL"));
            if (dataObj == null) {
                Log.e(TAG, "❌ 标注消息的data字段为空");
                return;
            }
            Map<String, Object> data;
            // 🔧 处理不同的data类型
            if (dataObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                data = dataMap;
            } else {
                Log.e(TAG, "❌ data字段类型不正确: " + dataObj.getClass().getName());
                return;
            }
            Log.d(TAG, "标注数据内容:");
            Log.d(TAG, "  - action: " + data.get("action"));
            Log.d(TAG, "  - toolType: " + data.get("toolType"));
            // 打印points信息
            Object pointsObj = data.get("points");
            if (pointsObj != null) {
                if (pointsObj instanceof List) {
                    Log.d(TAG, "  - points数量: " + ((List<?>) pointsObj).size());
                } else {
                    Log.d(TAG, "  - points类型: " + pointsObj.getClass().getName());
                }
            } else {
                Log.d(TAG, "  - points: null");
            }
            Log.d(TAG, "  - color: " + data.get("color"));
            Log.d(TAG, "  - strokeWidth: " + data.get("strokeWidth"));
            Log.d(TAG, "  - text: " + data.get("text"));
            Log.d(TAG, "  - fontSize: " + data.get("fontSize"));
            // 🔧 确保annotationOverlay已初始化
            if (annotationOverlay == null) {
                Log.e(TAG, "❌ AnnotationOverlay未初始化，无法显示标注");
                Log.e(TAG, "   提示: annotationOverlay变量可能为null，检查布局文件中的ID");
                return;
            }

            // 🔧 确保视频容器可见（标注层在视频容器内）
            if (videoContainer.getVisibility() != View.VISIBLE) {
                Log.w(TAG, "⚠️ 视频容器不可见，标注可能看不到");
            }

            // 🔧 在UI线程更新标注
            runOnUiThread(() -> {
                try {
                    Log.d(TAG, "开始调用annotationOverlay.addAnnotation()...");
                    annotationOverlay.addAnnotation(data);
                    Log.d(TAG, "✅ 标注已添加到AnnotationOverlay");

                    // 检查标注层是否可见
                    if (annotationOverlay.getVisibility() != View.VISIBLE) {
                        Log.w(TAG, "⚠️ AnnotationOverlay不可见，设置为可见");
                        annotationOverlay.setVisibility(View.VISIBLE);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "❌ 添加标注失败", e);
                    e.printStackTrace();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "❌ 处理标注消息失败", e);
            e.printStackTrace();
        }
    }

    private void toggleAudio() {
        audioEnabled = !audioEnabled;
        if (localAudioTrack != null) {
            localAudioTrack.setEnabled(audioEnabled);
        }
        audioButton.setText(audioEnabled ? "静音" : "取消静音");
    }

    private void toggleVideo() {
        videoEnabled = !videoEnabled;
        if (localVideoTrack != null) {
            localVideoTrack.setEnabled(videoEnabled);
        }
        videoButton.setText(videoEnabled ? "关闭摄像头" : "打开摄像头");
    }

    private void showUserList() {
        userListContainer.setVisibility(View.VISIBLE);
        videoContainer.setVisibility(View.GONE);
    }

    private void showVideoCall() {
        userListContainer.setVisibility(View.GONE);
        videoContainer.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 页面不可见时清空 AI 叠加层，避免恢复后残留旧框
        mainHandler.removeCallbacks(aiBoxClearRunnable);
        if (aiBoxOverlay != null) {
            aiBoxOverlay.clear();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacks(aiBoxClearRunnable);
        if (peerConnection != null) {
            peerConnection.close();
        }
        if (videoCapturer != null) {
            try {
                videoCapturer.stopCapture();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        if (signalingClient != null) {
            signalingClient.disconnect();
        }
        if (eglBase != null) {
            eglBase.release();
        }
    }

    @Override protected void handleVoiceCommand(String text) {
        String cmd = normalizeVoiceCommand(text);
        if (incomingCallDialog != null && incomingCallDialog.isShowing()) {
            if ("接听".equals(cmd)) press(incomingCallDialog.getButton(AlertDialog.BUTTON_POSITIVE));
            if ("拒绝".equals(cmd)) press(incomingCallDialog.getButton(AlertDialog.BUTTON_NEGATIVE));
            return;
        }
        if (!hasWindowFocus()) return;
        if ("挂断".equals(cmd) || "取消呼叫".equals(cmd)) {
            if (currentCallUserId != null) hangup();
            return;
        }
        if ("首页".equals(cmd) && currentCallUserId != null) hangup();
        super.handleVoiceCommand(cmd);
    }

    @Override protected boolean handleExtraCommand(String cmd) {
        if (videoContainer.isShown()) {
            switch (cmd) {
                case "静音": case "关闭麦克风": return !audioEnabled || press(audioButton);
                case "取消静音": case "打开麦克风": return audioEnabled || press(audioButton);
                case "关闭摄像头": return !videoEnabled || press(videoButton);
                case "打开摄像头": return videoEnabled || press(videoButton);
                default: return false;
            }
        }
        if (!userListContainer.isShown() || currentCallUserId != null || !cmd.startsWith("呼叫")) return false;
        int i = com.example.eyeandroidproject.Utils.VoiceCommands.itemIndex(cmd);
        if (cmd.equals("呼叫") && userAdapter.getItemCount() == 1) i = 0;
        if (!userAdapter.callAt(i)) Toast.makeText(this, "请按列表顺序呼叫空闲用户，例如“呼叫第一位”", Toast.LENGTH_SHORT).show();
        return true;
    }
}
