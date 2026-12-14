package com.example.eyeandroidproject.API;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.eyeandroidproject.OV.SignalMessage;
import com.google.gson.Gson;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * WebSocket 信令客户端
 */
public class SignalingClient {
    private static final String TAG = "SignalingClient";

    private WebSocket webSocket;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Map<String, MessageListener> messageListeners = new HashMap<>();

    public interface MessageListener {
        void onMessage(SignalMessage message);
    }

    public interface ConnectionListener {
        void onConnected();
        void onDisconnected();
        void onError(String error);
    }

    /**
     * 连接到信令服务器
     */
    public void connect(String url, ConnectionListener listener) {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .build();

        Request request = new Request.Builder()
                .url(url)
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                Log.d(TAG, "WebSocket connected");
                mainHandler.post(listener::onConnected);
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                try {
                    SignalMessage message = gson.fromJson(text, SignalMessage.class);
                    // 🔧 只记录非ICE候选消息，避免日志刷屏
                    if (!"ice_candidate".equals(message.getType())) {
                        Log.d(TAG, "📩 收到: " + message.getType());
                    }
                    handleMessage(message);
                } catch (Exception e) {
                    Log.e(TAG, "Error parsing message", e);
                }
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                Log.d(TAG, "WebSocket closing: " + reason);
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                Log.d(TAG, "WebSocket closed: " + reason);
                mainHandler.post(listener::onDisconnected);
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.e(TAG, "WebSocket error", t);
                mainHandler.post(() -> listener.onError(t.getMessage()));
            }
        });
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "Client closed");
            webSocket = null;
        }
        messageListeners.clear();
    }

    /**
     * 发送消息
     */
    public void send(SignalMessage message) {
        if (webSocket != null) {
            String json = gson.toJson(message);
            webSocket.send(json);
            // 🔧 只记录非ICE候选消息，避免日志刷屏
            if (!"ice_candidate".equals(message.getType())) {
                Log.d(TAG, "📤 发送: " + message.getType());
            }
        } else {
            Log.e(TAG, "WebSocket is not connected");
        }
    }

    /**
     * 注册消息监听器
     */
    public void addMessageListener(String messageType, MessageListener listener) {
        messageListeners.put(messageType, listener);
    }

    /**
     * 移除消息监听器
     */
    public void removeMessageListener(String messageType) {
        messageListeners.remove(messageType);
    }

    /**
     * 处理收到的消息
     */
    private void handleMessage(SignalMessage message) {
        MessageListener listener = messageListeners.get(message.getType());
        if (listener != null) {
            mainHandler.post(() -> listener.onMessage(message));
        }
    }

    /**
     * 检查连接状态
     */
    public boolean isConnected() {
        return webSocket != null;
    }
}


