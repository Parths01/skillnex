package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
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
    @Autowired com.learnova.repository.ExamRepository exams;
    @Autowired com.learnova.repository.QuestionRepository questions;

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    public void testGetExams() throws Exception {
        perform(get("/api/exams").param("size", "5000")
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
        perform(post("/api/exams"))
                .andExpect(status().isForbidden());

        perform(post("/api/quizzes"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher1@gmail.com", roles = "TEACHER")
    public void testCreateExamValidationFailureUsesConsistentErrorBody() throws Exception {
        perform(post("/api/exams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    public void testStartAndSubmitExamAttempt() throws Exception {
        var fresh = exams.save(com.learnova.model.Exam.builder().title("Integrity test exam").durationMinutes(30).status("active").build());
        var question = questions.save(com.learnova.model.Question.builder().examId(fresh.getId()).questionText("Test question").optionA("A").optionB("B").correctOption("A").marks(2).build());
        String startResponse = perform(post("/api/exams/{examId}/start", fresh.getId())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("in_progress"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<?, ?> map = objectMapper.readValue(startResponse, Map.class);
        Long attemptId = Long.valueOf(map.get("id").toString());

        perform(post("/api/exams/{examId}/start", fresh.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(attemptId))
                .andExpect(jsonPath("$.remainingSeconds").isNumber());
        // Submit answers
        Map<String, String> answers = Map.of(question.getId().toString(), "A");

        perform(post("/api/exams/attempts/" + attemptId + "/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(answers)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.score").value(2))
                .andExpect(jsonPath("$.percentage").value(100));
        perform(get("/api/exams/attempts/{id}/result", attemptId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewItems[0].studentAnswer").value("A"))
                .andExpect(jsonPath("$.reviewItems[0].correctAnswer").value("A"));
        perform(post("/api/exams/{examId}/start", fresh.getId()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(attemptId)).andExpect(jsonPath("$.status").value("completed"));
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }

}
