package com.example.eyeandroidproject.Utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

public class ServerAddressStore {

    public interface AddressListener {
        void onAddressUpdated(String ip, int port);
    }

    private static final String PREF_NAME = "server_address_prefs";
    private static final String KEY_SERVER_IP = "server_ip";
    private static final String KEY_SERVER_PORT = "server_port";

    private static final String DEFAULT_SERVER_IP = "192.168.181.51";
    private static final int DEFAULT_SERVER_PORT = 8706;
    /** 广播地址可达性探测的 TCP 连接超时 */
    private static final int REACHABILITY_TIMEOUT_MS = 1000;

    private static volatile String cachedIp = DEFAULT_SERVER_IP;
    private static volatile int cachedPort = DEFAULT_SERVER_PORT;

    private static SharedPreferences sharedPreferences;
    private static AddressListener listener;

    private ServerAddressStore() {
    }

    public static void init(Context context) {
        if (sharedPreferences == null) {
            sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            cachedIp = sharedPreferences.getString(KEY_SERVER_IP, DEFAULT_SERVER_IP);
            cachedPort = sharedPreferences.getInt(KEY_SERVER_PORT, DEFAULT_SERVER_PORT);
            Log.i("ServerAddressStore", "初始化地址: " + cachedIp + ":" + cachedPort);
        }
    }

    public static synchronized void updateServerAddress(String ip, int port) {
        if (sharedPreferences == null) {
            return;
        }
        if (TextUtils.isEmpty(ip) || port <= 0) {
            return;
        }
        boolean changed = !ip.equals(cachedIp) || port != cachedPort;
        cachedIp = ip;
        cachedPort = port;
        sharedPreferences.edit()
                .putString(KEY_SERVER_IP, ip)
                .putInt(KEY_SERVER_PORT, port)
                .apply();
        Log.i("ServerAddressStore", "地址更新: " + cachedIp + ":" + cachedPort + " changed=" + changed);
        if (changed && listener != null) {
            listener.onAddressUpdated(ip, port);
        }
    }

    /**
     * 仅在广播地址确实可达时才更新已保存的地址，避免不可达的广播覆盖可用配置。
     * 可达性用短超时 TCP 连接探测，探测在后台线程执行，不阻塞广播接收线程。
     */
    public static void updateServerAddressIfReachable(String ip, int port) {
        if (sharedPreferences == null || TextUtils.isEmpty(ip) || port <= 0) {
            return;
        }
        if (ip.equals(cachedIp) && port == cachedPort) {
            return;
        }
        new Thread(() -> {
            Socket socket = new Socket();
            boolean reachable = false;
            try {
                socket.connect(new InetSocketAddress(ip, port), REACHABILITY_TIMEOUT_MS);
                reachable = true;
            } catch (IOException e) {
                Log.w("ServerAddressStore", "广播地址不可达，保留原地址: " + ip + ":" + port
                        + "（" + e.getClass().getSimpleName() + ": " + e.getMessage() + "）");
            } finally {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            if (reachable) {
                Log.i("ServerAddressStore", "广播地址可达，更新地址: " + ip + ":" + port);
                updateServerAddress(ip, port);
            }
        }, "server-address-probe").start();
    }

    public static void setAddressListener(AddressListener addressListener) {
        listener = addressListener;
    }

    public static void clearAddressListener() {
        listener = null;
    }

    public static boolean isUsingDefaultAddress() {
        return DEFAULT_SERVER_IP.equals(cachedIp) && DEFAULT_SERVER_PORT == cachedPort;
    }

    public static String getServerIp() {
        return cachedIp;
    }

    public static int getServerPort() {
        return cachedPort;
    }

    public static String getBaseUrl() {
        return "http://" + cachedIp + ":" + cachedPort + "/api/";
    }

    public static String getWsUrl() {
        return "ws://" + cachedIp + ":" + cachedPort + "/api/ws/signaling";
    }
}
