package com.learnova.service;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationService {

    // In-memory notification store (to be swapped with Supabase Realtime / JPA in production)
    private final Map<UUID, List<Map<String, Object>>> notificationsStore = new ConcurrentHashMap<>();
    private long idCounter = 1;

    public List<Map<String, Object>> getNotifications(UUID userId) {
        return notificationsStore.getOrDefault(userId, new ArrayList<>());
    }

    public void markAsRead(UUID notificationId) {
        notificationsStore.values().forEach(list ->
            list.stream()
                .filter(n -> notificationId.toString().equals(n.get("id")))
                .forEach(n -> n.put("isRead", true))
        );
    }

    public void sendNotification(UUID userId, String title, String message, String type) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("id", UUID.randomUUID().toString());
        notification.put("userId", userId);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("isRead", false);
        notification.put("createdAt", java.time.LocalDateTime.now().toString());

        notificationsStore.computeIfAbsent(userId, k -> new ArrayList<>()).add(0, notification);
    }
}
