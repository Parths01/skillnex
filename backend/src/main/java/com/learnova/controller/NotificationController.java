package com.learnova.controller;

import com.learnova.dto.NotificationBroadcastRequest;
import com.learnova.dto.NotificationRecipient;
import com.learnova.model.Notification;
import com.learnova.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/recipients")
    public ResponseEntity<List<NotificationRecipient>> getRecipients() {
        return ResponseEntity.ok(notificationService.getActiveRecipients());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<Notification>> get(@PathVariable Long userId, Authentication authentication) {
        if (!isUser(authentication, userId)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(notificationService.getNotifications(userId));
    }

    @GetMapping("/{userId}/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@PathVariable Long userId, Authentication authentication) {
        if (!isUser(authentication, userId)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(userId)));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id, Authentication authentication) {
        if (authentication == null || !notificationService.isNotificationOwner(id, authentication.getName())) {
            return ResponseEntity.status(403).build();
        }
        notificationService.markAsRead(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/user/{userId}/read-all")
    public ResponseEntity<Void> markAllRead(@PathVariable Long userId, Authentication authentication) {
        if (!isUser(authentication, userId)) {
            return ResponseEntity.status(403).build();
        }
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<List<Notification>> create(@Valid @RequestBody NotificationBroadcastRequest request) {
        return ResponseEntity.ok(notificationService.sendToUsers(
                request.getUserIds(), request.getTitle(), request.getMessage(), request.getType()));
    }

    private boolean isUser(Authentication authentication, Long userId) {
        return authentication != null && userId != null
                && notificationService.isOwner(authentication.getName(), userId);
    }
}
