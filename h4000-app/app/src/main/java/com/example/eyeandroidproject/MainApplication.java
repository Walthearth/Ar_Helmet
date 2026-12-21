package com.example.eyeandroidproject;

import android.app.Application;
import android.net.wifi.WifiManager;
import android.util.Log;

import com.example.eyeandroidproject.Utils.RokidVoiceManager;
import com.example.eyeandroidproject.Utils.ServerAddressStore;
import com.example.eyeandroidproject.Utils.UdpBroadcastReceiver;

public class MainApplication extends Application {

    private static final String TAG = "MainApplication";
    private static final int UDP_LISTEN_PORT = 9898;

    private UdpBroadcastReceiver receiver;
    private WifiManager.MulticastLock multicastLock;

    @Override
    public void onCreate() {
        super.onCreate();
        // The bound speech process must not start a second UDP discovery listener.
        if (android.os.Build.VERSION.SDK_INT >= 28 && getProcessName().endsWith(":camera_voice")) return;
        ServerAddressStore.init(this);
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wifiManager != null) {
            multicastLock = wifiManager.createMulticastLock("udp-broadcast-lock");
            multicastLock.setReferenceCounted(false);
            multicastLock.acquire();
            Log.i(TAG, "MulticastLock已获取");
        } else {
            Log.w(TAG, "WifiManager为空，无法获取MulticastLock");
        }

        receiver = new UdpBroadcastReceiver(UDP_LISTEN_PORT, (ip, port) -> {
            Log.i(TAG, "Received server address: " + ip + ":" + port);
            // 仅当广播地址可达时才覆盖已保存地址
            ServerAddressStore.updateServerAddressIfReachable(ip, port);
        });
        receiver.start();
        Log.i(TAG, "UDP监听已启动，等待服务器广播...");

        // 初始化 Rokid Glass3 SDK 并注册离线语音指令（非 Rokid 设备上自动忽略）
        RokidVoiceManager.init(this);
    }

    @Override
    public void onTerminate() {
        if (receiver != null) {
            receiver.stop();
        }
        if (multicastLock != null && multicastLock.isHeld()) {
            multicastLock.release();
        }
        super.onTerminate();
    }
}
