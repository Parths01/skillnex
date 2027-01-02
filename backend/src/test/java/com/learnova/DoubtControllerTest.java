package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import com.learnova.repository.UserRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.DoubtRepository;
import com.learnova.model.User;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    @Autowired private ExamRepository exams;
    @Autowired private ExamAttemptRepository attempts;
    @Autowired private DoubtRepository doubts;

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
    @Transactional
    public void testSubmitDoubt() throws Exception {
        User student = createIsolatedStudent();
        Map<String, Object> body = Map.of(
                "studentId", student.getId(),
                "subjectId", 1,
                "subjectName", "Mathematics",
                "question", "How does the quadratic formula work?"
        );
        mockMvc.perform(post("/api/doubts").with(user(student.getEmail()).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.question").value("How does the quadratic formula work?"));
    }

    @Test
    @Transactional
    public void testActiveExamPreventsStudentFromUsingDoubtAI() throws Exception {
        User student = createIsolatedStudent();
        Exam exam = exams.save(Exam.builder().title("Academic policy integration exam").durationMinutes(30).status("active").build());
        ExamAttempt attempt = ExamAttempt.builder().examId(exam.getId()).studentId(student.getId()).status("in_progress").build();
        attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(20));
        attempts.saveAndFlush(attempt);
        Map<String, Object> body = Map.of("studentId", student.getId(), "subjectId", 1,
                "subjectName", "Mathematics", "question", "How does the quadratic formula work?");
        mockMvc.perform(post("/api/doubts").with(user(student.getEmail()).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Skillnex AI supports study material, explanations, and practice only. Remove personal data and do not request live exam answers."));
        assertTrue(doubts.findByStudentId(student.getId()).isEmpty());
    }

    private User createIsolatedStudent() {
        return userRepository.saveAndFlush(User.builder()
                .email("doubt-" + UUID.randomUUID() + "@example.test")
                .fullName("Doubt Test Student")
                .role("student")
                .isActive(true)
                .build());
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testStudentsCannotReadAllDoubts() throws Exception {
        mockMvc.perform(get("/api/doubts"))
                .andExpect(status().isForbidden());
    }
}
