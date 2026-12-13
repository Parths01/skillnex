package com.learnova.service;

import com.learnova.model.Notification;
import com.learnova.model.User;
import com.learnova.repository.NotificationRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private NotificationService notificationService;

    @Test
    void mapsActiveRecipientsAndChecksUserOwnership() {
        User user = user(3L, true);
        when(userRepository.findByIsActiveTrueOrderByFullNameAsc()).thenReturn(List.of(user));
        when(userRepository.findByEmail("three@example.test")).thenReturn(Optional.of(user));
        when(userRepository.findByEmail("missing@example.test")).thenReturn(Optional.empty());

        assertEquals(1, notificationService.getActiveRecipients().size());
        assertEquals(true, notificationService.isOwner("three@example.test", 3L));
        assertFalse(notificationService.isOwner("missing@example.test", 3L));
    }

    @Test
    void notificationOwnershipRequiresBothNotificationAndMatchingRecipient() {
        Notification notification = Notification.builder().id(8L).userId(3L).build();
        when(notificationRepository.findById(8L)).thenReturn(Optional.of(notification));
        when(notificationRepository.findById(9L)).thenReturn(Optional.empty());
        when(userRepository.findByEmail("three@example.test")).thenReturn(Optional.of(user(3L, true)));

        assertEquals(true, notificationService.isNotificationOwner(8L, "three@example.test"));
        assertFalse(notificationService.isNotificationOwner(9L, "three@example.test"));
    }

    @Test
    void sendsOneNotificationPerUniqueActiveRecipient() {
        when(userRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(user(1L, true), user(2L, true)));
        when(notificationRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<Notification> saved = notificationService.sendToUsers(
                Arrays.asList(1L, 1L, null, 2L), "Update", "Exam scheduled", null);

        assertEquals(2, saved.size());
        assertEquals("info", saved.get(0).getType());
        assertFalse(saved.get(0).getIsRead());
        verify(userRepository).findAllById(List.of(1L, 2L));
    }

    @Test
    void rejectsEmptyOrUnavailableRecipients() {
        ResponseStatusException noRecipients = assertThrows(ResponseStatusException.class,
                () -> notificationService.sendToUsers(null, "Title", "Message", "info"));
        assertEquals(HttpStatus.BAD_REQUEST, noRecipients.getStatusCode());

        when(userRepository.findAllById(List.of(1L))).thenReturn(List.of(user(1L, false)));
        ResponseStatusException unavailable = assertThrows(ResponseStatusException.class,
                () -> notificationService.sendToUsers(List.of(1L), "Title", "Message", "info"));
        assertEquals(HttpStatus.BAD_REQUEST, unavailable.getStatusCode());
        verify(notificationRepository, never()).saveAll(anyList());
    }

    @Test
    void createsWelcomeNotificationForEmptyListsAndProvidesPagedResults() {
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(3L)).thenReturn(new ArrayList<>());
        when(notificationRepository.countByUserId(3L)).thenReturn(0L);
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(3L, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of()));

        List<Notification> welcome = notificationService.getNotifications(3L);
        notificationService.getNotifications(3L, PageRequest.of(0, 10));

        assertEquals(1, welcome.size());
        assertEquals("system", welcome.get(0).getType());
        verify(notificationRepository).save(any(Notification.class));
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(3L, PageRequest.of(0, 10));
    }

    @Test
    void marksSingleAndAllUnreadNotificationsAsRead() {
        Notification single = Notification.builder().id(5L).isRead(false).build();
        Notification first = Notification.builder().id(6L).isRead(false).build();
        Notification second = Notification.builder().id(7L).isRead(false).build();
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(single));
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());
        when(notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(3L))
                .thenReturn(List.of(first, second));
        when(notificationRepository.countByUserIdAndIsReadFalse(3L)).thenReturn(2L);

        notificationService.markAsRead(5L);
        notificationService.markAsRead(99L);
        notificationService.markAllAsRead(3L);

        assertEquals(true, single.getIsRead());
        assertEquals(true, first.getIsRead());
        assertEquals(true, second.getIsRead());
        assertEquals(2L, notificationService.getUnreadCount(3L));
        verify(notificationRepository, org.mockito.Mockito.times(3)).save(any(Notification.class));
    }

    private User user(Long id, boolean active) {
        return User.builder().id(id).email(id + "@example.test").fullName("User " + id)
                .role("student").isActive(active).build();
    }
}
