package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.repository.UserRepository;
import com.learnova.repository.NotificationRepository;
import com.learnova.model.Notification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminsCanListSafeNotificationRecipients() throws Exception {
        perform(get("/api/notifications/recipients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "STUDENT_SELF")
    void studentsCannotListRecipientsOrSendNotifications() throws Exception {
        perform(get("/api/notifications/recipients"))
                .andExpect(status().isForbidden());

        perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userIds", List.of(1),
                                "title", "Notice",
                                "message", "Hello"
                        ))))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminsCanSendNotificationToSelectedUsers() throws Exception {
        Long recipientId = userRepository.findByEmail("student@skillnex.com")
                .orElseThrow()
                .getId();

        perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userIds", List.of(recipientId),
                                "title", "Schedule update",
                                "message", "Your class starts at 10 AM.",
                                "type", "info"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].userId").value(recipientId))
                .andExpect(jsonPath("$[0].title").value("Schedule update"));
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    void studentsCannotReadOrMutateAnotherUsersNotifications() throws Exception {
        Long otherUserId = userRepository.findByEmail("student1@gmail.com").orElseThrow().getId();
        Notification notification = notificationRepository.save(Notification.builder()
                .userId(otherUserId)
                .title("Private")
                .message("Private notification")
                .type("info")
                .isRead(false)
                .build());

        perform(get("/api/notifications/{userId}", otherUserId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
        perform(get("/api/notifications/{userId}/unread-count", otherUserId))
                .andExpect(status().isForbidden());
        perform(put("/api/notifications/{id}/read", notification.getId()))
                .andExpect(status().isForbidden());
        perform(put("/api/notifications/user/{userId}/read-all", otherUserId))
                .andExpect(status().isForbidden());

        org.junit.jupiter.api.Assertions.assertFalse(
                notificationRepository.findById(notification.getId()).orElseThrow().getIsRead());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }

}
