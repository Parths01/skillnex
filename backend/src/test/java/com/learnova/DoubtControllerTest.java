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

@SpringBootTest
@AutoConfigureMockMvc
public class DoubtControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "STUDENT_SELF")
    public void testGetDoubts() throws Exception {
        mockMvc.perform(get("/api/doubts/student/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @WithMockUser(roles = "STUDENT_SELF")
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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.question").value("How does the quadratic formula work?"));
    }

    @Test
    @WithMockUser(roles = "STUDENT_SELF")
    public void testStudentsCannotReadAllDoubts() throws Exception {
        mockMvc.perform(get("/api/doubts"))
                .andExpect(status().isForbidden());
    }
}
