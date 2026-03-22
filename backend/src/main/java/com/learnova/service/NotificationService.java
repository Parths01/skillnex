package com.learnova.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationService {
    private final Map<Long, List<Map<String, Object>>> notificationsStore = new ConcurrentHashMap<>();

    public List<Map<String, Object>> getNotifications(Long userId) {
        return notificationsStore.getOrDefault(userId, new ArrayList<>());
    }

    public void markAsRead(Long notificationId) {
        notificationsStore.values().forEach(list ->
            list.stream()
                .filter(n -> notificationId.equals(n.get("id")))
                .forEach(n -> n.put("isRead", true))
        );
    }

    public void sendNotification(Long userId, String title, String message, String type) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("id", System.currentTimeMillis());
        notification.put("userId", userId);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("isRead", false);
        notification.put("createdAt", java.time.LocalDateTime.now().toString());
        notificationsStore.computeIfAbsent(userId, k -> new ArrayList<>()).add(0, notification);
    }
}
