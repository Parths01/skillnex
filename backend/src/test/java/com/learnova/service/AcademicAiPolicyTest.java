package com.learnova.service;

import com.learnova.exception.AcademicAiPolicyException;
import com.learnova.model.ExamAttempt;
import com.learnova.model.User;
import com.learnova.repository.ExamAttemptRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AcademicAiPolicyTest {
    @AfterEach void clearAuthentication() { SecurityContextHolder.clearContext(); }

    @Test void actualActiveExamPreventsAiButExpiredAttemptDoesNot() {
        var attempts = mock(ExamAttemptRepository.class);
        var authorization = mock(ResourceAuthorizationService.class);
        var auth = new UsernamePasswordAuthenticationToken("student@example.test", null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT")));
        SecurityContextHolder.getContext().setAuthentication(auth);
        when(authorization.currentUser(auth)).thenReturn(User.builder().id(2L).build());
        ExamAttempt active = ExamAttempt.builder().studentId(2L).status("in_progress").build();
        active.setDeadlineAt(LocalDateTime.now().plusMinutes(10));
        when(attempts.findByStudentIdAndStatus(2L, "in_progress")).thenReturn(List.of(active));
        AcademicAiPolicy policy = new AcademicAiPolicy(attempts, authorization);
        assertThrows(AcademicAiPolicyException.class, policy::assertAvailableForCurrentStudent);
        active.setDeadlineAt(LocalDateTime.now().minusMinutes(1));
        assertDoesNotThrow(policy::assertAvailableForCurrentStudent);
    }
    @Test void academicTopicsIncludingCybersecurityAndPracticeAreAccepted() {
        for (String question : List.of("Explain database security and password hashing",
                "Generate multiple-choice practice questions on matrices", "Analyze the themes of The Tempest",
                "Explain the physics of projectile motion")) {
            assertDoesNotThrow(() -> AcademicAiPolicy.requireText(question, 1000));
        }
    }
}
