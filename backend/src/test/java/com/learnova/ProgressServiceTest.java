package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import com.learnova.repository.UserRepository;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ProgressServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testGetProgressOverview() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        mockMvc.perform(get("/api/progress/student/{studentId}/overview", studentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectsEnrolled").exists())
                .andExpect(jsonPath("$.overallProgress").exists());
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testMarkTopicComplete() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        Map<String, Object> body = Map.of("subjectId", 1);
        mockMvc.perform(post("/api/progress/student/{studentId}/complete-topic", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").exists());
    }
}
