package com.example.train_operate.service.impl;

import com.example.train_operate.service.OnlineUserService;
import com.example.train_operate.ws.model.OnlineUser;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class OnlineUserServiceImpl implements OnlineUserService {
    private final Map<String, OnlineUser> onlineUsersBySession = new HashMap<>();
    private final Map<String, OnlineUser> onlineUsersByUserId = new HashMap<>();

    @Override
    public synchronized void userOnline(String userId, String userName, String displayName,
                                        String deviceType, WebSocketSession session) {
        if (!session.isOpen()) {
            return;
        }
        String sessionId = session.getId();
        String label = displayName == null || displayName.isBlank() ? userName : displayName;
        userOffline(sessionId);
        OnlineUser user = new OnlineUser(userId, userName, label, sessionId, deviceType, session);
        onlineUsersBySession.put(sessionId, user);
        onlineUsersByUserId.put(userId, user);
    }

    @Override
    public synchronized void userOffline(String sessionId) {
        OnlineUser user = onlineUsersBySession.remove(sessionId);
        // A reconnect may already have replaced the entry for this account.
        if (user != null && onlineUsersByUserId.get(user.getUserId()) == user) {
            onlineUsersByUserId.remove(user.getUserId());
        }
    }

    @Override
    public synchronized Optional<OnlineUser> getBySessionId(String sessionId) {
        // The close callback still needs to find a session that has just closed.
        return Optional.ofNullable(onlineUsersBySession.get(sessionId));
    }

    @Override
    public synchronized Optional<OnlineUser> getByUserId(String userId) {
        return Optional.ofNullable(onlineUsersByUserId.get(userId)).filter(this::hasOpenSession);
    }

    @Override
    public synchronized List<OnlineUser> getAllOnlineUsers() {
        return onlineUsersByUserId.values().stream()
                .filter(this::hasOpenSession)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public List<OnlineUser> getOnlineUserByDeviceType(String deviceType) {
        return getAllOnlineUsers().stream()
                .filter(user -> user.getDeviceType().equals(deviceType))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public synchronized void updateLastActive(String sessionId) {
        getBySessionId(sessionId).ifPresent(OnlineUser::updateLastActive);
    }

    @Override
    public synchronized void setCallStatus(String userId, String status) {
        getByUserId(userId).ifPresent(user -> user.setCallStatus(status));
    }

    @Override
    public synchronized String getCallStatus(String userId) {
        return getByUserId(userId).map(OnlineUser::getCallStatus).orElse("OFFLINE");
    }

    @Override
    public boolean isUserOnline(String userId) {
        return getByUserId(userId).isPresent();
    }

    @Override
    public int getOnlineUserCount() {
        return getAllOnlineUsers().size();
    }

    @Override
    public synchronized void cleanInactiveUsers(long timeoutSeconds) {
        Instant cutoff = Instant.now().minusSeconds(timeoutSeconds);
        List<String> expiredSessions = onlineUsersBySession.values().stream()
                .filter(user -> !hasOpenSession(user) || user.getLastActive().isBefore(cutoff))
                .map(OnlineUser::getSessionId)
                .toList();
        expiredSessions.forEach(this::userOffline);
    }

    private boolean hasOpenSession(OnlineUser user) {
        WebSocketSession session = user.getSession();
        return session != null && session.isOpen();
    }
}
