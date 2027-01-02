package com.learnova;

import com.learnova.model.ExamAttempt;
import com.learnova.model.User;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProctoringControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    private User owner;
    private ExamAttempt ownedAttempt;
    private ExamAttempt otherAttempt;

    @BeforeEach
    void setUp() {
        owner = userRepository.findByEmail("student@skillnex.com").orElseThrow();
        ownedAttempt = examAttemptRepository.save(ExamAttempt.builder()
                .examId(1L).studentId(owner.getId()).status("in_progress").build());
        User otherStudent = userRepository.save(User.builder()
                .email("proctoring-other-" + System.nanoTime() + "@example.test")
                .fullName("Other Student").role("student").build());
        otherAttempt = examAttemptRepository.save(ExamAttempt.builder()
                .examId(1L).studentId(otherStudent.getId()).status("in_progress").build());
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    void logsViolationWithAuthenticatedAttemptOwnerAndReturnsCreated() throws Exception {
        perform(post("/api/proctor/log")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"examAttemptId":%d,"studentId":999999,"violationType":"tab_switch"}
                                """.formatted(ownedAttempt.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examAttemptId").value(ownedAttempt.getId()))
                .andExpect(jsonPath("$.studentId").value(owner.getId()))
                .andExpect(jsonPath("$.warningCount").value(1));
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    void rejectsInvalidViolationPayload() throws Exception {
        perform(post("/api/proctor/log")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"violationType\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"));
    }

    @Test
    void requiresAuthenticationToLogViolation() throws Exception {
        perform(post("/api/proctor/log")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"examAttemptId\":1,\"violationType\":\"tab_switch\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    void forbidsLoggingForAnotherStudentsAttempt() throws Exception {
        perform(post("/api/proctor/log")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"examAttemptId":%d,"violationType":"tab_switch"}
                                """.formatted(otherAttempt.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }

}
