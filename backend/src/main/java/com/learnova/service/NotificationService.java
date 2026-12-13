package com.learnova.service;

import com.learnova.dto.NotificationRecipient;
import com.learnova.model.Notification;
import com.learnova.model.User;
import com.learnova.repository.NotificationRepository;
import com.learnova.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    public List<NotificationRecipient> getActiveRecipients() {
        return userRepository.findByIsActiveTrueOrderByFullNameAsc().stream()
                .map(user -> new NotificationRecipient(user.getId(), user.getFullName(), user.getEmail(), user.getRole()))
                .toList();
    }

    public boolean isOwner(String email, Long userId) {
        return userRepository.findByEmail(email)
                .map(user -> user.getId().equals(userId))
                .orElse(false);
    }

    public boolean isNotificationOwner(Long notificationId, String email) {
        return notificationRepository.findById(notificationId)
                .map(notification -> isOwner(email, notification.getUserId()))
                .orElse(false);
    }

    @Transactional
    public List<Notification> sendToUsers(List<Long> userIds, String title, String message, String type) {
        List<Long> uniqueIds = userIds == null ? List.of() : userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (uniqueIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select at least one recipient");
        }

        List<User> recipients = userRepository.findAllById(uniqueIds);
        if (recipients.size() != uniqueIds.size() || recipients.stream().anyMatch(user -> !Boolean.TRUE.equals(user.getIsActive()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more recipients are unavailable");
        }

        LocalDateTime now = LocalDateTime.now();
        List<Notification> notifications = new ArrayList<>();
        for (User recipient : recipients) {
            notifications.add(Notification.builder()
                    .userId(recipient.getId())
                    .title(title)
                    .message(message)
                    .type(type != null && !type.isBlank() ? type : "info")
                    .isRead(false)
                    .createdAt(now)
                    .build());
        }
        return notificationRepository.saveAll(notifications);
    }

    public List<Notification> getNotifications(Long userId) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (list.isEmpty()) {
            Notification welcome = Notification.builder()
                    .userId(userId)
                    .title("Welcome to Skillnex! 🎓")
                    .message("Start exploring your subjects, practicing quizzes, and taking AI-proctored exams.")
                    .type("system")
                    .isRead(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            notificationRepository.save(welcome);
            list.add(welcome);
        }
        return list;
    }

    public Page<Notification> getNotifications(Long userId, Pageable pageable) {
        if (notificationRepository.countByUserId(userId) == 0) {
            getNotifications(userId);
        }
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    public void markAsRead(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setIsRead(true);
            notificationRepository.save(n);
        });
    }

    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
        for (Notification n : unread) {
            n.setIsRead(true);
            notificationRepository.save(n);
        }
    }

}
