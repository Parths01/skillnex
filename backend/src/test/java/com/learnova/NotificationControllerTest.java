package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminsCanListSafeNotificationRecipients() throws Exception {
        mockMvc.perform(get("/api/notifications/recipients"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    @WithMockUser(roles = "STUDENT_SELF")
    void studentsCannotListRecipientsOrSendNotifications() throws Exception {
        mockMvc.perform(get("/api/notifications/recipients"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/notifications")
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

        mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userIds", List.of(recipientId),
                                "title", "Schedule update",
                                "message", "Your class starts at 10 AM.",
                                "type", "info"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(recipientId))
                .andExpect(jsonPath("$[0].title").value("Schedule update"));
    }
}
