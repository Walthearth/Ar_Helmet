package com.example.eyeandroidproject.Manager;

import android.content.Context;
import android.util.Log;


import com.example.eyeandroidproject.API.SignalingClient;
import com.example.eyeandroidproject.OV.SignalMessage;

import org.webrtc.AudioSource;
import org.webrtc.AudioTrack;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraEnumerator;
import org.webrtc.DataChannel;
import org.webrtc.DefaultVideoDecoderFactory;
import org.webrtc.DefaultVideoEncoderFactory;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoSource;
import org.webrtc.VideoTrack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * WebRTC 管理器
 * 负责 WebRTC 连接和媒体流管理
 */
public class WebRTCManager {
    private static final String TAG = "WebRTCManager";
    private static final String LOCAL_STREAM_ID = "local_stream";
    private static final String VIDEO_TRACK_ID = "video_track";
    private static final String AUDIO_TRACK_ID = "audio_track";

    private final Context context;
    private final SignalingClient signalingClient;
    private PeerConnectionFactory peerConnectionFactory;
    private PeerConnection peerConnection;
    private VideoCapturer videoCapturer;
    private VideoSource videoSource;
    private AudioSource audioSource;
    private MediaStream localStream;
    private VideoTrack localVideoTrack;
    private AudioTrack localAudioTrack;
    private VideoTrack remoteVideoTrack;
    private EglBase eglBase;
    private SurfaceTextureHelper surfaceTextureHelper;

    private String roomId;
    private String userId;
    private String remoteUserId;
    private boolean isInitiator = false;

    public interface WebRTCListener {
        void onLocalStream(MediaStream stream);
        void onRemoteStream(MediaStream stream);
        void onConnectionStateChange(PeerConnection.PeerConnectionState state);
    }

    private WebRTCListener listener;

    public WebRTCManager(Context context, SignalingClient signalingClient) {
        this.context = context;
        this.signalingClient = signalingClient;
        initPeerConnectionFactory();
        setupSignalingHandlers();
    }

    /**
     * 初始化 PeerConnectionFactory
     */
    private void initPeerConnectionFactory() {
        PeerConnectionFactory.InitializationOptions initOptions =
                PeerConnectionFactory.InitializationOptions.builder(context)
                        .setEnableInternalTracer(true)
                        .createInitializationOptions();
        PeerConnectionFactory.initialize(initOptions);

        eglBase = EglBase.create();

        PeerConnectionFactory.Options options = new PeerConnectionFactory.Options();
        peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(new DefaultVideoEncoderFactory(
                        eglBase.getEglBaseContext(), true, true))
                .setVideoDecoderFactory(new DefaultVideoDecoderFactory(eglBase.getEglBaseContext()))
                .setOptions(options)
                .createPeerConnectionFactory();

        Log.d(TAG, "PeerConnectionFactory已初始化");
    }

    /**
     * 设置信令处理器
     */
    private void setupSignalingHandlers() {
        signalingClient.addMessageListener("joined", this::handleJoined);
        signalingClient.addMessageListener("new_user", this::handleNewUser);
        signalingClient.addMessageListener("offer", this::handleOffer);
        signalingClient.addMessageListener("answer", this::handleAnswer);
        signalingClient.addMessageListener("candidate", this::handleCandidate);
        signalingClient.addMessageListener("user_left", this::handleUserLeft);
    }

    /**
     * 加入房间
     */
    public void joinRoom(String roomId, String userId) {
        this.roomId = roomId;
        this.userId = userId;

        // 创建本地媒体流
        createLocalStream();

        // 发送加入房间消息
        SignalMessage message = new SignalMessage("join", roomId, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("clientType", "android");
        message.setData(data);
        signalingClient.send(message);
    }

    /**
     * 创建本地媒体流
     */
    private void createLocalStream() {
        try {
            localStream = peerConnectionFactory.createLocalMediaStream(LOCAL_STREAM_ID);

            // 创建视频轨道
            videoCapturer = createVideoCapturer();
            if (videoCapturer != null) {
                try {
                    videoSource = peerConnectionFactory.createVideoSource(videoCapturer.isScreencast());
                    surfaceTextureHelper = SurfaceTextureHelper.create("CaptureThread", eglBase.getEglBaseContext());
                    videoCapturer.initialize(surfaceTextureHelper, context, videoSource.getCapturerObserver());
                    videoCapturer.startCapture(1280, 720, 30);

                    localVideoTrack = peerConnectionFactory.createVideoTrack(VIDEO_TRACK_ID, videoSource);
                    localVideoTrack.setEnabled(true);
                    localStream.addTrack(localVideoTrack);
                    Log.d(TAG, "视频通道创建成功");
                } catch (Exception e) {
                    Log.e(TAG, "视频通道创建失败", e);
                }
            } else {
                Log.e(TAG, "视频捕获器创建失败");
            }

            // 创建音频轨道
            try {
                MediaConstraints audioConstraints = new MediaConstraints();
                audioConstraints.mandatory.add(new MediaConstraints.KeyValuePair("googEchoCancellation", "true"));
                audioConstraints.mandatory.add(new MediaConstraints.KeyValuePair("googNoiseSuppression", "true"));
                audioSource = peerConnectionFactory.createAudioSource(audioConstraints);
                localAudioTrack = peerConnectionFactory.createAudioTrack(AUDIO_TRACK_ID, audioSource);
                localAudioTrack.setEnabled(true);
                localStream.addTrack(localAudioTrack);
                Log.d(TAG, "音频通道创建成功");
            } catch (Exception e) {
                Log.e(TAG, "音频通道创建失败", e);
            }

            if (listener != null) {
                listener.onLocalStream(localStream);
            }

            Log.d(TAG, "本地流创建成功");
        } catch (Exception e) {
            Log.e(TAG, "本地流创建失败", e);
        }
    }

    /**
     * 创建视频捕获器
     */
    private VideoCapturer createVideoCapturer() {
        try {
            CameraEnumerator enumerator = new Camera2Enumerator(context);
            String[] deviceNames = enumerator.getDeviceNames();

            if (deviceNames == null || deviceNames.length == 0) {
                Log.e(TAG, "未发现相机设备");
                return null;
            }

            // 优先使用前置摄像头
            for (String deviceName : deviceNames) {
                try {
                    if (enumerator.isFrontFacing(deviceName)) {
                        VideoCapturer capturer = enumerator.createCapturer(deviceName, null);
                        if (capturer != null) {
                            Log.d(TAG, "前置摄像头：" + deviceName);
                            return capturer;
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "前置摄像头打开失败：" + deviceName, e);
                }
            }

            // 如果没有前置摄像头，使用后置摄像头
            for (String deviceName : deviceNames) {
                try {
                    if (!enumerator.isFrontFacing(deviceName)) {
                        VideoCapturer capturer = enumerator.createCapturer(deviceName, null);
                        if (capturer != null) {
                            Log.d(TAG, "后置摄像头: " + deviceName);
                            return capturer;
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "后置摄像头打开失败：" + deviceName, e);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "捕获视频异常", e);
        }

        return null;
    }

    /**
     * 创建 PeerConnection
     */
    private void createPeerConnection() {
        List<PeerConnection.IceServer> iceServers = new ArrayList<>();
        iceServers.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
        iceServers.add(PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer());

        PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;

        peerConnection = peerConnectionFactory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {
            @Override
            public void onIceCandidate(IceCandidate iceCandidate) {
                Log.d(TAG, "onIceCandidate: " + iceCandidate.sdp);
                sendIceCandidate(iceCandidate);
            }

            @Override
            public void onAddStream(MediaStream mediaStream) {
                Log.d(TAG, "onAddStream");
                if (mediaStream.videoTracks.size() > 0) {
                    remoteVideoTrack = mediaStream.videoTracks.get(0);
                }
                if (listener != null) {
                    listener.onRemoteStream(mediaStream);
                }
            }

            @Override
            public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                Log.d(TAG, "onConnectionChange: " + newState);
                if (listener != null) {
                    listener.onConnectionStateChange(newState);
                }
            }

            @Override
            public void onSignalingChange(PeerConnection.SignalingState signalingState) {
                Log.d(TAG, "onSignalingChange: " + signalingState);
            }

            @Override
            public void onIceConnectionChange(PeerConnection.IceConnectionState iceConnectionState) {
                Log.d(TAG, "onIceConnectionChange: " + iceConnectionState);
            }

            @Override
            public void onIceConnectionReceivingChange(boolean b) {
            }

            @Override
            public void onIceGatheringChange(PeerConnection.IceGatheringState iceGatheringState) {
                Log.d(TAG, "onIceGatheringChange: " + iceGatheringState);
            }

            @Override
            public void onRemoveStream(MediaStream mediaStream) {
                Log.d(TAG, "onRemoveStream");
            }

            @Override
            public void onDataChannel(DataChannel dataChannel) {
            }

            @Override
            public void onRenegotiationNeeded() {
                Log.d(TAG, "onRenegotiationNeeded");
            }

            @Override
            public void onAddTrack(RtpReceiver rtpReceiver, MediaStream[] mediaStreams) {
            }

            @Override
            public void onIceCandidatesRemoved(IceCandidate[] iceCandidates) {
                Log.d(TAG, "onIceCandidatesRemoved");
            }
        });

        // 添加本地流
        peerConnection.addStream(localStream);
        Log.d(TAG, "PeerConnection created");
    }

    /**
     * 创建并发送 Offer
     */
    private void createOffer() {
        MediaConstraints constraints = new MediaConstraints();
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"));

        peerConnection.createOffer(new SdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sessionDescription) {
                Log.d(TAG, "Create offer success");
                peerConnection.setLocalDescription(new SdpObserver() {
                    @Override
                    public void onSetSuccess() {
                        Log.d(TAG, "Set local description success");
                        sendOffer(sessionDescription);
                    }

                    @Override
                    public void onSetFailure(String s) {
                        Log.e(TAG, "Set local description failed: " + s);
                    }

                    @Override
                    public void onCreateSuccess(SessionDescription sessionDescription) {
                    }

                    @Override
                    public void onCreateFailure(String s) {
                    }
                }, sessionDescription);
            }

            @Override
            public void onSetSuccess() {
            }

            @Override
            public void onCreateFailure(String s) {
                Log.e(TAG, "Create offer failed: " + s);
            }

            @Override
            public void onSetFailure(String s) {
            }
        }, constraints);
    }

    /**
     * 发送 Offer
     */
    private void sendOffer(SessionDescription sdp) {
        SignalMessage message = new SignalMessage("offer", roomId, userId);
        message.setTargetId(remoteUserId);
        Map<String, Object> data = new HashMap<>();
        data.put("type", sdp.type.canonicalForm());
        data.put("sdp", sdp.description);
        message.setData(data);
        signalingClient.send(message);
    }

    /**
     * 发送 Answer
     */
    private void sendAnswer(SessionDescription sdp) {
        SignalMessage message = new SignalMessage("answer", roomId, userId);
        message.setTargetId(remoteUserId);
        Map<String, Object> data = new HashMap<>();
        data.put("type", sdp.type.canonicalForm());
        data.put("sdp", sdp.description);
        message.setData(data);
        signalingClient.send(message);
    }

    /**
     * 发送 ICE Candidate
     */
    private void sendIceCandidate(IceCandidate candidate) {
        SignalMessage message = new SignalMessage("candidate", roomId, userId);
        message.setTargetId(remoteUserId);
        Map<String, Object> data = new HashMap<>();
        data.put("candidate", candidate.sdp);
        data.put("sdpMid", candidate.sdpMid);
        data.put("sdpMLineIndex", candidate.sdpMLineIndex);
        message.setData(data);
        signalingClient.send(message);
    }

    /**
     * 处理加入成功
     */
    private void handleJoined(SignalMessage message) {
        Log.d(TAG, "Joined room");
        Map<String, Object> data = message.getData();
        isInitiator = (Boolean) data.get("isInitiator");
    }

    /**
     * 处理新用户加入
     */
    private void handleNewUser(SignalMessage message) {
        Log.d(TAG, "New user joined: " + message.getSenderId());
        remoteUserId = message.getSenderId();
        createPeerConnection();
        createOffer();
    }

    /**
     * 处理 Offer
     */
    private void handleOffer(SignalMessage message) {
        Log.d(TAG, "Received offer");
        remoteUserId = message.getSenderId();

        if (peerConnection == null) {
            createPeerConnection();
        }

        Map<String, Object> data = message.getData();
        String sdp = (String) data.get("sdp");
        SessionDescription sessionDescription = new SessionDescription(SessionDescription.Type.OFFER, sdp);

        peerConnection.setRemoteDescription(new SdpObserver() {
            @Override
            public void onSetSuccess() {
                Log.d(TAG, "Set remote description success");
                createAnswer();
            }

            @Override
            public void onSetFailure(String s) {
                Log.e(TAG, "Set remote description failed: " + s);
            }

            @Override
            public void onCreateSuccess(SessionDescription sessionDescription) {
            }

            @Override
            public void onCreateFailure(String s) {
            }
        }, sessionDescription);
    }

    /**
     * 创建 Answer
     */
    private void createAnswer() {
        MediaConstraints constraints = new MediaConstraints();
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"));
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"));

        peerConnection.createAnswer(new SdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sessionDescription) {
                Log.d(TAG, "Create answer success");
                peerConnection.setLocalDescription(new SdpObserver() {
                    @Override
                    public void onSetSuccess() {
                        Log.d(TAG, "Set local description success");
                        sendAnswer(sessionDescription);
                    }

                    @Override
                    public void onSetFailure(String s) {
                        Log.e(TAG, "Set local description failed: " + s);
                    }

                    @Override
                    public void onCreateSuccess(SessionDescription sessionDescription) {
                    }

                    @Override
                    public void onCreateFailure(String s) {
                    }
                }, sessionDescription);
            }

            @Override
            public void onSetSuccess() {
            }

            @Override
            public void onCreateFailure(String s) {
                Log.e(TAG, "Create answer failed: " + s);
            }

            @Override
            public void onSetFailure(String s) {
            }
        }, constraints);
    }

    /**
     * 处理 Answer
     */
    private void handleAnswer(SignalMessage message) {
        Log.d(TAG, "Received answer");
        Map<String, Object> data = message.getData();
        String sdp = (String) data.get("sdp");
        SessionDescription sessionDescription = new SessionDescription(SessionDescription.Type.ANSWER, sdp);

        peerConnection.setRemoteDescription(new SdpObserver() {
            @Override
            public void onSetSuccess() {
                Log.d(TAG, "Set remote description success");
            }

            @Override
            public void onSetFailure(String s) {
                Log.e(TAG, "Set remote description failed: " + s);
            }

            @Override
            public void onCreateSuccess(SessionDescription sessionDescription) {
            }

            @Override
            public void onCreateFailure(String s) {
            }
        }, sessionDescription);
    }

    /**
     * 处理 ICE Candidate
     */
    private void handleCandidate(SignalMessage message) {
        Log.d(TAG, "Received ICE candidate");
        Map<String, Object> data = message.getData();
        String candidateSdp = (String) data.get("candidate");
        String sdpMid = (String) data.get("sdpMid");
        int sdpMLineIndex = ((Double) data.get("sdpMLineIndex")).intValue();

        IceCandidate candidate = new IceCandidate(sdpMid, sdpMLineIndex, candidateSdp);
        peerConnection.addIceCandidate(candidate);
    }

    /**
     * 处理用户离开
     */
    private void handleUserLeft(SignalMessage message) {
        Log.d(TAG, "User left");
        closeConnection();
    }

    /**
     * 切换音频
     */
    public boolean toggleAudio() {
        if (localAudioTrack != null) {
            boolean enabled = !localAudioTrack.enabled();
            localAudioTrack.setEnabled(enabled);
            return enabled;
        }
        return false;
    }

    /**
     * 切换视频
     */
    public boolean toggleVideo() {
        if (localVideoTrack != null) {
            boolean enabled = !localVideoTrack.enabled();
            localVideoTrack.setEnabled(enabled);
            return enabled;
        }
        return false;
    }

    /**
     * 关闭连接
     */
    private void closeConnection() {
        if (peerConnection != null) {
            peerConnection.close();
            peerConnection = null;
        }
        remoteVideoTrack = null;
    }

    /**
     * 离开房间
     */
    public void leaveRoom() {
        if (roomId != null && userId != null) {
            SignalMessage message = new SignalMessage("leave", roomId, userId);
            signalingClient.send(message);
        }
        closeConnection();
    }

    /**
     * 清理资源
     */
    public void dispose() {
        leaveRoom();

        if (videoCapturer != null) {
            try {
                videoCapturer.stopCapture();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            videoCapturer.dispose();
            videoCapturer = null;
        }

        if (surfaceTextureHelper != null) {
            surfaceTextureHelper.dispose();
            surfaceTextureHelper = null;
        }

        if (videoSource != null) {
            videoSource.dispose();
            videoSource = null;
        }

        if (audioSource != null) {
            audioSource.dispose();
            audioSource = null;
        }

        if (peerConnectionFactory != null) {
            peerConnectionFactory.dispose();
            peerConnectionFactory = null;
        }

        if (eglBase != null) {
            eglBase.release();
            eglBase = null;
        }
    }

    public void setListener(WebRTCListener listener) {
        this.listener = listener;
    }

    public VideoTrack getLocalVideoTrack() {
        return localVideoTrack;
    }

    public VideoTrack getRemoteVideoTrack() {
        return remoteVideoTrack;
    }

    public EglBase getEglBase() {
        return eglBase;
    }
}

