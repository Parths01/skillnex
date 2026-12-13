package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@AutoConfigureMockMvc
public class ExamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "STUDENT")
    public void testGetExams() throws Exception {
        mockMvc.perform(get("/api/exams").param("size", "5000")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.totalElements").exists())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    public void testAdminCannotCreateExamOrQuiz() throws Exception {
        mockMvc.perform(post("/api/exams"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/quizzes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher1@gmail.com", roles = "TEACHER")
    public void testCreateExamValidationFailureUsesConsistentErrorBody() throws Exception {
        mockMvc.perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    public void testStartAndSubmitExamAttempt() throws Exception {
        // Start attempt for Exam 1; the authenticated identity determines the student.
        String startResponse = mockMvc.perform(post("/api/exams/1/start")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("in_progress"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<?, ?> map = objectMapper.readValue(startResponse, Map.class);
        Long attemptId = Long.valueOf(map.get("id").toString());

        // Submit answers
        Map<String, String> answers = Map.of("1", "A", "2", "A");

        mockMvc.perform(post("/api/exams/attempts/" + attemptId + "/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(answers)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.score").exists())
                .andExpect(jsonPath("$.percentage").exists());
    }
}
