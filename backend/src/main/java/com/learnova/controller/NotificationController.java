package com.learnova.controller;

import com.learnova.dto.NotificationBroadcastRequest;
import com.learnova.dto.NotificationRecipient;
import com.learnova.model.Notification;
import com.learnova.service.NotificationService;
import com.learnova.service.ResourceAuthorizationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;
    private final ResourceAuthorizationService authorizationService;

    public NotificationController(
            NotificationService notificationService, ResourceAuthorizationService authorizationService) {
        this.notificationService = notificationService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/recipients")
    public ResponseEntity<List<NotificationRecipient>> getRecipients() {
        return ResponseEntity.ok(notificationService.getActiveRecipients());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<Page<Notification>> get(
            @PathVariable Long userId, Authentication authentication, Pageable pageable) {
        authorizationService.requireSelfOrAdmin(authentication, userId);
        return ResponseEntity.ok(notificationService.getNotifications(userId, pageable));
    }

    @GetMapping("/{userId}/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(@PathVariable Long userId, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, userId);
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(userId)));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireNotificationOwnerOrAdmin(authentication, id);
        notificationService.markAsRead(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/user/{userId}/read-all")
    public ResponseEntity<Void> markAllRead(@PathVariable Long userId, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, userId);
        notificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<List<Notification>> create(@Valid @RequestBody NotificationBroadcastRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.sendToUsers(
                request.getUserIds(), request.getTitle(), request.getMessage(), request.getType()));
    }
}
