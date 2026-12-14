package com.example.train_operate.config;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;

@Component
@EnableScheduling
public class UdpBroadcastConfig {

    private static final Logger log = LoggerFactory.getLogger(UdpBroadcastConfig.class);
    private static final String BROADCAST_ADDRESS = "255.255.255.255";
    private static final int BROADCAST_PORT = 9898;

    @Value("${server.port:8706}")
    private int serverPort;

    private DatagramSocket socket;

    @Scheduled(fixedDelay = 5000, initialDelay = 2000)
    public void broadcastServerAddress() {
        try {
            if (socket == null || socket.isClosed()) {
                socket = new DatagramSocket();
                socket.setBroadcast(true);
                log.info("UDP广播 socket 初始化完成");
            }
            String localIp = getLocalIpAddress();
            if (localIp == null) {
                log.warn("未获取到本机IP，跳过本次广播");
                return;
            }
            String message = "EYE_SERVER|" + localIp + "|" + serverPort;
            byte[] data = message.getBytes(StandardCharsets.UTF_8);
            InetAddress broadcastAddress = InetAddress.getByName(BROADCAST_ADDRESS);
            DatagramPacket packet = new DatagramPacket(
                    data,
                    data.length,
                    broadcastAddress,
                    BROADCAST_PORT
            );
            socket.send(packet);
            String subnetBroadcast = getSubnetBroadcast(localIp);
            if (subnetBroadcast != null && !BROADCAST_ADDRESS.equals(subnetBroadcast)) {
                DatagramPacket subnetPacket = new DatagramPacket(
                        data,
                        data.length,
                        InetAddress.getByName(subnetBroadcast),
                        BROADCAST_PORT
                );
                socket.send(subnetPacket);
                log.info("UDP广播已发送: {}:{} -> {}:{}", localIp, serverPort, subnetBroadcast, BROADCAST_PORT);
            }
            log.info("UDP广播已发送: {}:{} -> {}:{}", localIp, serverPort, BROADCAST_ADDRESS, BROADCAST_PORT);
        } catch (Exception e) {
            log.warn("UDP广播失败", e);
        }
    }

    private String getLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            String fallbackIp = null;
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }
                String name = networkInterface.getName();
                String displayName = networkInterface.getDisplayName();
                if (isVirtualAdapter(name, displayName)) {
                    continue;
                }
                String ip = getIpv4Address(networkInterface);
                if (ip == null) {
                    continue;
                }
                if (isWifiAdapter(name, displayName)) {
                    return ip;
                }
                if (fallbackIp == null) {
                    fallbackIp = ip;
                }
            }
            return fallbackIp;
        } catch (Exception ignored) {
        }
        return null;
    }

    private boolean isVirtualAdapter(String name, String displayName) {
        String combined = (name + " " + displayName).toLowerCase();
        return combined.contains("vmnet") || combined.contains("vmware")
                || combined.contains("virtual") || combined.contains("vbox")
                || combined.contains("hyper-v");
    }

    private boolean isWifiAdapter(String name, String displayName) {
        String combined = (name + " " + displayName).toLowerCase();
        return combined.contains("wlan") || combined.contains("wi-fi")
                || combined.contains("wireless") || combined.contains("wifi");
    }

    private String getIpv4Address(NetworkInterface networkInterface) {
        Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
        while (addresses.hasMoreElements()) {
            java.net.InetAddress address = addresses.nextElement();
            if (address.isLoopbackAddress()) {
                continue;
            }
            String hostAddress = address.getHostAddress();
            if (hostAddress.contains(":")) {
                continue; // skip IPv6
            }
            return hostAddress;
        }
        return null;
    }

    private String getSubnetBroadcast(String ip) {
        if (ip == null) {
            return null;
        }
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return null;
        }
        return parts[0] + "." + parts[1] + "." + parts[2] + ".255";
    }

    @PreDestroy
    public void shutdown() {
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
}
