package com.example.eyeandroidproject.Utils;

import android.util.Log;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class UdpBroadcastReceiver {

    private static final String TAG = "UdpBroadcastReceiver";

    public interface OnServerAddressListener {
        void onAddress(String ip, int port);
    }

    private final int listenPort;
    private final OnServerAddressListener listener;
    private DatagramSocket socket;
    private Thread receiveThread;
    private volatile boolean running = false;

    public UdpBroadcastReceiver(int listenPort, OnServerAddressListener listener) {
        this.listenPort = listenPort;
        this.listener = listener;
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        Log.i(TAG, "启动UDP监听: port=" + listenPort);
        receiveThread = new Thread(this::listenLoop, "udp-broadcast-receiver");
        receiveThread.start();
    }

    public synchronized void stop() {
        running = false;
        if (socket != null) {
            socket.close();
            socket = null;
        }
        if (receiveThread != null) {
            receiveThread.interrupt();
            receiveThread = null;
        }
    }

    private void listenLoop() {
        try {
            socket = new DatagramSocket(listenPort);
            socket.setBroadcast(true);
            Log.i(TAG, "UDP socket绑定成功，开始接收广播");
            byte[] buffer = new byte[512];
            while (running) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                String message = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                Log.i(TAG, "收到广播: " + message);
                parseMessage(message);
            }
        } catch (SocketException e) {
            if (running) {
                Log.e(TAG, "Socket error", e);
            }
        } catch (Exception e) {
            if (running) {
                Log.e(TAG, "Receive error", e);
            }
        } finally {
            if (socket != null) {
                socket.close();
            }
        }
    }

    private void parseMessage(String message) {
        if (message == null || !message.startsWith("EYE_SERVER|")) {
            return;
        }
        try {
            String payload = message.substring("EYE_SERVER|".length());
            String[] parts = payload.split("\\|");
            if (parts.length >= 2) {
                String ip = parts[0].trim();
                int port = Integer.parseInt(parts[1].trim());
                Log.i(TAG, "解析广播地址: " + ip + ":" + port);
                if (listener != null) {
                    listener.onAddress(ip, port);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Parse error: " + message, e);
        }
    }
}
