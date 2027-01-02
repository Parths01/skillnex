package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.model.Doubt;
import com.learnova.model.ExamAttempt;
import com.learnova.model.ProctoringLog;
import com.learnova.model.User;
import com.learnova.repository.DoubtRepository;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ProctoringLogRepository;
import com.learnova.repository.UserRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OwnershipAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ExamAttemptRepository attemptRepository;
    @Autowired private com.learnova.repository.ExamRepository exams;
    @Autowired private com.learnova.repository.QuestionRepository questions;
    @Autowired
    private DoubtRepository doubtRepository;
    @Autowired
    private ProctoringLogRepository proctoringLogRepository;

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void startAttemptUsesAuthenticatedStudentInsteadOfSubmittedStudentId() throws Exception {
        User caller = user("student1@gmail.com");
        User other = user("student2@gmail.com");

        var exam = exams.save(com.learnova.model.Exam.builder().title("Ownership standalone fixture").durationMinutes(30).status("active").build());
        questions.save(com.learnova.model.Question.builder().examId(exam.getId()).questionText("Ownership question")
                .optionA("One").optionB("Two").correctOption("A").marks(1).build());
        perform(post("/api/exams/{id}/start", exam.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("studentId", other.getId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(caller.getId()));
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void doubtSubmissionUsesAuthenticatedStudentInsteadOfSubmittedStudentId() throws Exception {
        User caller = user("student1@gmail.com");
        User other = user("student2@gmail.com");

        perform(post("/api/doubts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", other.getId(),
                                "question", "How do I solve this equation?"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(caller.getId()));
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void studentCannotSubmitOrReadAnotherStudentsAttempt() throws Exception {
        ExamAttempt attempt = createAttempt(user("student2@gmail.com"));

        perform(post("/api/exams/attempts/{attemptId}/submit", attempt.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("1", "A"))))
                .andExpect(status().isForbidden());

        perform(get("/api/exams/attempts/{attemptId}/result", attempt.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void studentCannotReadAnotherStudentsDoubtOrProgress() throws Exception {
        User other = user("student2@gmail.com");
        Doubt doubt = doubtRepository.save(Doubt.builder()
                .studentId(other.getId())
                .question("Private question")
                .status("open")
                .build());

        perform(get("/api/doubts/{id}", doubt.getId()))
                .andExpect(status().isForbidden());

        perform(get("/api/doubts/student/{studentId}", other.getId()))
                .andExpect(status().isForbidden());

        perform(get("/api/progress/student/{studentId}", other.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void studentCannotLogViolationsAgainstOrTerminateAnotherStudentsAttempt() throws Exception {
        ExamAttempt attempt = createAttempt(user("student2@gmail.com"));

        perform(post("/api/proctor/log")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examAttemptId", attempt.getId(),
                                "studentId", attempt.getStudentId(),
                                "violationType", "tab_switch"
                        ))))
                .andExpect(status().isForbidden());

        perform(post("/api/proctor/terminate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "attemptId", attempt.getId(),
                                "reason", "client requested termination"
                        ))))
                .andExpect(status().isForbidden());

        assertEquals(0, proctoringLogRepository.countByExamAttemptIdAndViolationType(attempt.getId(), "tab_switch"));
        assertEquals("in_progress", attemptRepository.findById(attempt.getId()).orElseThrow().getStatus());
    }

    private User user(String email) {
        return userRepository.findByEmail(email).orElseThrow();
    }

    private ExamAttempt createAttempt(User student) {
        return attemptRepository.save(ExamAttempt.builder()
                .examId(1L)
                .studentId(student.getId())
                .score(0)
                .status("in_progress")
                .build());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }
}
