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
    @Autowired private com.learnova.repository.SubjectRepository subjects;
    @Autowired private com.learnova.repository.ClassRepository classes;
    @Autowired private com.learnova.repository.EnrollmentRepository enrollments;
    @Autowired private com.learnova.repository.NotificationRepository notifications;

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testGetDoubts() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        perform(get("/api/doubts/student/{studentId}", studentId)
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
                "subjectName", "Mathematics",
                "question", "How does the quadratic formula work?"
        );
        perform(post("/api/doubts").with(user(student.getEmail()).roles("STUDENT"))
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
        Map<String, Object> body = Map.of("studentId", student.getId(),
                "subjectName", "Mathematics", "question", "How does the quadratic formula work?");
        perform(post("/api/doubts").with(user(student.getEmail()).roles("STUDENT"))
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
    @Transactional
    void teacherSeesAndAnswersOnlyEnrolledStudentsInAssignedSubject() throws Exception {
        User learner = createIsolatedStudent(), outsider = createIsolatedStudent();
        User teacher = userRepository.saveAndFlush(User.builder().email("teacher-" + UUID.randomUUID() + "@example.test").fullName("Teacher").role("teacher").isActive(true).build());
        var classroom = classes.saveAndFlush(com.learnova.model.ClassEntity.builder().name("Doubt test class").build());
        var subject = subjects.saveAndFlush(com.learnova.model.Subject.builder().name("Algorithms").classId(classroom.getId()).teacherId(teacher.getId()).build());
        enrollments.saveAndFlush(com.learnova.model.Enrollment.builder().studentId(learner.getId()).classId(classroom.getId()).build());
        var allowed = doubts.saveAndFlush(com.learnova.model.Doubt.builder().studentId(learner.getId()).subjectId(subject.getId()).question("Explain BFS").build());
        var blocked = doubts.saveAndFlush(com.learnova.model.Doubt.builder().studentId(outsider.getId()).subjectId(subject.getId()).question("Private unrelated question").build());
        perform(get("/api/doubts").with(user(teacher.getEmail()).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(allowed.getId()));
        perform(get("/api/doubts/{id}", blocked.getId()).with(user(teacher.getEmail()).roles("TEACHER")))
                .andExpect(status().isForbidden());
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/doubts/{id}/ai-solve", blocked.getId()).with(user(teacher.getEmail()).roles("TEACHER")))
                .andExpect(status().isForbidden());
        var put = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/doubts/{id}/answer", blocked.getId());
        perform(put.with(user(teacher.getEmail()).roles("TEACHER")).contentType(MediaType.APPLICATION_JSON).content("{\"teacherAnswer\":\"BFS visits layers.\"}"))
                .andExpect(status().isForbidden());
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/doubts/{id}/answer", allowed.getId())
                .with(user(teacher.getEmail()).roles("TEACHER")).contentType(MediaType.APPLICATION_JSON).content("{\"teacherAnswer\":\"BFS visits layers.\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.teacherAnswer").value("BFS visits layers."));
        assertTrue(notifications.findByUserIdOrderByCreatedAtDesc(learner.getId()).stream().anyMatch(n -> "doubt".equals(n.getType())));
        assertTrue(notifications.findByUserIdOrderByCreatedAtDesc(outsider.getId()).isEmpty());
        var exam = exams.saveAndFlush(Exam.builder().title("Active learner assessment").durationMinutes(30).status("active").build());
        var active = ExamAttempt.builder().examId(exam.getId()).studentId(learner.getId()).status("in_progress").build();
        active.setDeadlineAt(LocalDateTime.now().plusMinutes(15));
        attempts.saveAndFlush(active);
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/doubts/{id}/ai-solve", allowed.getId()).with(user(teacher.getEmail()).roles("TEACHER")))
                .andExpect(status().isForbidden());
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/doubts/{id}/answer", allowed.getId()).with(user(teacher.getEmail()).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"teacherAnswer\":\"Do not replace during assessment.\"}")).andExpect(status().isForbidden());
        perform(post("/api/doubts").with(user(outsider.getEmail()).roles("STUDENT")).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("question", "Explain BFS", "subjectId", subject.getId())))).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testStudentsCannotReadAllDoubts() throws Exception {
        perform(get("/api/doubts"))
                .andExpect(status().isForbidden());
    }
    private org.springframework.test.web.servlet.ResultActions perform(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(IsolatedMockClient.address()));
    }
}
