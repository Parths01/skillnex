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
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class DoubtControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testGetDoubts() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        mockMvc.perform(get("/api/doubts/student/{studentId}", studentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testSubmitDoubt() throws Exception {
        Map<String, Object> body = Map.of(
                "studentId", 1,
                "subjectId", 1,
                "subjectName", "Mathematics",
                "question", "How does the quadratic formula work?"
        );
        mockMvc.perform(post("/api/doubts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.question").value("How does the quadratic formula work?"));
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testStudentsCannotReadAllDoubts() throws Exception {
        mockMvc.perform(get("/api/doubts"))
                .andExpect(status().isForbidden());
    }
}
