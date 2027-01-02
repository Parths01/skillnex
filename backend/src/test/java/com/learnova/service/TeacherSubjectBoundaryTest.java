package com.learnova.service;

import com.learnova.controller.AIAssistantController;
import com.learnova.dto.ChatRequest;
import com.learnova.model.Subject;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Topic;
import com.learnova.model.User;
import com.learnova.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TeacherSubjectBoundaryTest {
    UserRepository users = mock(UserRepository.class);
    SubjectRepository subjects = mock(SubjectRepository.class);
    TopicRepository topics = mock(TopicRepository.class);
    EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    ExamRepository exams = mock(ExamRepository.class);
    ExamAttemptRepository attempts = mock(ExamAttemptRepository.class);
    ResourceAuthorizationService access;
    Subject classSubject = Subject.builder().id(50L).name("Class material").classId(8L).teacherId(10L).build();
    Subject standalone = Subject.builder().id(51L).name("Open study").teacherId(10L).build();

    @BeforeEach void setup() {
        access = new ResourceAuthorizationService(users, attempts, exams,
                mock(DoubtRepository.class), subjects, mock(NotificationRepository.class), mock(QuestionRepository.class),
                mock(QuizRepository.class), topics, enrollments);
        when(subjects.findById(50L)).thenReturn(Optional.of(classSubject));
        when(subjects.findById(51L)).thenReturn(Optional.of(standalone));
    }

    @Test void classReadersAreAssignedTeacherEnrolledStudentAndAdminOnly() {
        var owner = actor(10L, "teacher");
        var other = actor(11L, "teacher");
        var learner = actor(20L, "student");
        var outside = actor(21L, "student");
        var admin = actor(30L, "admin");
        when(enrollments.existsByStudentIdAndClassId(20L, 8L)).thenReturn(true);
        assertSame(classSubject, access.requireSubjectReader(owner, 50L));
        assertSame(classSubject, access.requireSubjectReader(learner, 50L));
        assertSame(classSubject, access.requireSubjectReader(admin, 50L));
        assertThrows(AccessDeniedException.class, () -> access.requireSubjectReader(other, 50L));
        assertThrows(AccessDeniedException.class, () -> access.requireSubjectReader(outside, 50L));
        assertSame(standalone, access.requireSubjectReader(outside, 51L));
        assertSame(standalone, access.requireSubjectReader(other, 51L));
    }

    @Test void unauthorizedLinkedTopicAndAssistantContextAreRejectedBeforeGeneration() {
        var outside = actor(44L, "student");
        Topic topic = Topic.builder().id(60L).subjectId(50L).title("Private lesson").build();
        when(topics.findById(60L)).thenReturn(Optional.of(topic));
        assertThrows(AccessDeniedException.class, () -> access.requireTopicReader(outside, 60L));
        AIAssistantService assistant = mock(AIAssistantService.class);
        var controller = new AIAssistantController(assistant, access);
        var request = new ChatRequest("Explain the lesson", List.of(), null);
        request.setSubjectId(50L);
        assertThrows(AccessDeniedException.class, () -> controller.chat(request, outside));
        verifyNoInteractions(assistant);
    }

    @Test void teacherCannotReadForeignOrNonenrolledAssessmentAttempts() {
        var owner = actor(10L, "teacher");
        var foreign = actor(11L, "teacher");
        var enrolled = actor(20L, "student");
        var outsider = actor(21L, "student");
        when(enrollments.existsByStudentIdAndClassId(20L, 8L)).thenReturn(true);
        when(exams.findById(70L)).thenReturn(Optional.of(Exam.builder().id(70L).subjectId(50L).createdBy(10L).title("Assessment").build()));
        var valid = ExamAttempt.builder().id(80L).examId(70L).studentId(20L).build();
        var outside = ExamAttempt.builder().id(81L).examId(70L).studentId(21L).build();
        when(attempts.findById(80L)).thenReturn(Optional.of(valid));
        when(attempts.findById(81L)).thenReturn(Optional.of(outside));
        assertSame(valid, access.requireAttemptOwnerOrExamStaff(owner, 80L));
        assertThrows(AccessDeniedException.class, () -> access.requireAttemptOwnerOrExamStaff(owner, 81L));
        assertThrows(AccessDeniedException.class, () -> access.requireAttemptOwnerOrExamStaff(foreign, 80L));
        assertSame(valid, access.requireAttemptOwnerOrExamStaff(enrolled, 80L));
        assertSame(outside, access.requireAttemptOwnerOrExamStaff(outsider, 81L));
    }

    private Authentication actor(Long id, String role) {
        String email = role + id + "@example.test";
        var user = User.builder().id(id).email(email).fullName("Synthetic Actor").role(role).isActive(true).build();
        when(users.findByEmail(email)).thenReturn(Optional.of(user));
        return new UsernamePasswordAuthenticationToken(email, "test", List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(java.util.Locale.ROOT))));
    }
}
