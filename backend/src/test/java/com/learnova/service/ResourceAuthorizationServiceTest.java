package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Doubt;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Notification;
import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.model.User;
import com.learnova.repository.DoubtRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.NotificationRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.QuizRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceAuthorizationServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ExamAttemptRepository examAttemptRepository;
    @Mock
    private ExamRepository examRepository;
    @Mock
    private DoubtRepository doubtRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private QuizRepository quizRepository;
    @Mock
    private TopicRepository topicRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @InjectMocks
    private ResourceAuthorizationService authorizationService;

    @Test
    void requiresAnAuthenticatedKnownUserAndEnforcesSelfAccessUnlessStaff() {
        User student = user(1L, "student@example.test");
        when(userRepository.findByEmail("student@example.test")).thenReturn(Optional.of(student));

        assertEquals(student, authorizationService.currentUser(auth("student@example.test", "ROLE_STUDENT")));
        authorizationService.requireSelfOrAdmin(auth("student@example.test", "ROLE_STUDENT"), 1L);
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireSelfOrAdmin(auth("student@example.test", "ROLE_STUDENT"), 2L));
        authorizationService.requireSelfOrAdmin(auth("admin@example.test", "ROLE_ADMIN"), 2L);
        authorizationService.requireSelfOrStaff(auth("teacher@example.test", "ROLE_TEACHER"), 2L);
        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> authorizationService.currentUser(null));
        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> authorizationService.currentUser(auth("unknown@example.test", "ROLE_STUDENT")));
    }

    @Test
    void enforcesAttemptOwnershipAndAllowsAuthorizedExamStaffToReadResults() {
        ExamAttempt attempt = ExamAttempt.builder().id(8L).examId(4L).studentId(1L).build();
        User owner = user(1L, "student@example.test");
        User teacher = user(5L, "teacher@example.test");
        when(examAttemptRepository.findById(8L)).thenReturn(Optional.of(attempt));
        when(userRepository.findByEmail("student@example.test")).thenReturn(Optional.of(owner));
        when(userRepository.findByEmail("teacher@example.test")).thenReturn(Optional.of(teacher));
        when(examRepository.findById(4L)).thenReturn(Optional.of(Exam.builder().id(4L).createdBy(5L).build()));

        assertEquals(attempt, authorizationService.requireAttemptOwner(auth("student@example.test", "ROLE_STUDENT"), 8L));
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireAttemptOwner(auth("teacher@example.test", "ROLE_TEACHER"), 8L));
        assertEquals(attempt, authorizationService.requireAttemptOwner(auth("admin@example.test", "ROLE_ADMIN"), 8L));
        assertEquals(attempt, authorizationService.requireAttemptOwnerOrExamStaff(
                auth("teacher@example.test", "ROLE_TEACHER"), 8L));
        assertThrows(ResourceNotFoundException.class,
                () -> authorizationService.requireAttemptOwner(auth("student@example.test", "ROLE_STUDENT"), 99L));
        authorizationService.requireExamStaff(auth("teacher@example.test", "ROLE_TEACHER"), 4L);
    }

    @Test
    void validatesSubjectClassTopicQuizAndQuestionStaffScopes() {
        User teacher = user(5L, "teacher@example.test");
        Authentication teacherAuth = auth("teacher@example.test", "ROLE_TEACHER");
        when(userRepository.findByEmail("teacher@example.test")).thenReturn(Optional.of(teacher));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(Subject.builder().id(10L).teacherId(5L).build()));
        when(subjectRepository.findByClassId(2L)).thenReturn(List.of(Subject.builder().teacherId(5L).build()));
        when(topicRepository.findById(11L)).thenReturn(Optional.of(Topic.builder().id(11L).subjectId(10L).build()));
        when(quizRepository.findById(12L)).thenReturn(Optional.of(
                Quiz.builder().id(12L).createdBy(5L).topicId(11L).build()));
        when(questionRepository.findById(13L)).thenReturn(Optional.of(
                Question.builder().id(13L).quizId(12L).build()));
        Question subjectQuestion = Question.builder().id(14L).build();
        subjectQuestion.setSubjectId(10L);
        when(questionRepository.findById(14L)).thenReturn(Optional.of(subjectQuestion));
        when(questionRepository.findById(15L)).thenReturn(Optional.of(Question.builder().id(15L).build()));

        authorizationService.requireSubjectStaff(teacherAuth, 10L);
        authorizationService.requireClassStaff(teacherAuth, 2L);
        authorizationService.requireTopicStaff(teacherAuth, 11L);
        authorizationService.requireQuizStaff(teacherAuth, 12L);
        authorizationService.requireQuestionStaff(teacherAuth, 13L);
        authorizationService.requireQuestionStaff(teacherAuth, 14L);
        authorizationService.requireQuestionStaff(auth("admin@example.test", "ROLE_ADMIN"), 15L);
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireClassStaff(auth("teacher@example.test", "ROLE_TEACHER"), 99L));
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireQuestionStaff(auth("student@example.test", "ROLE_STUDENT"), 15L));
        assertThrows(ResourceNotFoundException.class,
                () -> authorizationService.requireTopicStaff(teacherAuth, 99L));
    }

    @Test
    void restrictsQuizOwnershipAndQuestionExamScope() {
        User teacher = user(5L, "teacher@example.test");
        when(userRepository.findByEmail("teacher@example.test")).thenReturn(Optional.of(teacher));
        when(quizRepository.findById(12L)).thenReturn(Optional.of(
                Quiz.builder().id(12L).createdBy(6L).topicId(11L).build()));
        when(topicRepository.findById(11L)).thenReturn(Optional.of(Topic.builder().id(11L).subjectId(10L).build()));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(Subject.builder().id(10L).teacherId(5L).build()));
        when(questionRepository.findById(16L)).thenReturn(Optional.of(
                Question.builder().id(16L).examId(4L).build()));
        when(examRepository.findById(4L)).thenReturn(Optional.of(Exam.builder().id(4L).createdBy(5L).build()));

        authorizationService.requireQuizStaff(auth("teacher@example.test", "ROLE_TEACHER"), 12L);
        authorizationService.requireQuestionStaff(auth("teacher@example.test", "ROLE_TEACHER"), 16L);

        when(quizRepository.findById(17L)).thenReturn(Optional.of(Quiz.builder().id(17L).createdBy(6L).build()));
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireQuizStaff(auth("teacher@example.test", "ROLE_TEACHER"), 17L));
    }

    @Test
    void authorizesDoubtOwnersAndTeachersAssignedToItsSubject() {
        Doubt doubt = Doubt.builder().id(20L).studentId(1L).subjectId(10L).build();
        User student = user(1L, "student@example.test");
        User teacher = user(5L, "teacher@example.test");
        when(doubtRepository.findById(20L)).thenReturn(Optional.of(doubt));
        when(notificationRepository.findById(30L)).thenReturn(Optional.of(
                Notification.builder().id(30L).userId(1L).build()));
        when(userRepository.findByEmail("student@example.test")).thenReturn(Optional.of(student));
        when(userRepository.findByEmail("teacher@example.test")).thenReturn(Optional.of(teacher));
        when(subjectRepository.findById(10L)).thenReturn(Optional.of(Subject.builder().id(10L).classId(2L).teacherId(5L).build()));

        when(enrollmentRepository.existsByStudentIdAndClassId(1L, 2L)).thenReturn(true);

        assertEquals(doubt, authorizationService.requireDoubtOwnerOrStaff(
                auth("student@example.test", "ROLE_STUDENT"), 20L));
        assertEquals(doubt, authorizationService.requireDoubtOwnerOrStaff(
                auth("teacher@example.test", "ROLE_TEACHER"), 20L));
        assertEquals(doubt, authorizationService.requireDoubtStaff(
                auth("teacher@example.test", "ROLE_TEACHER"), 20L));
        assertThrows(AccessDeniedException.class,
                () -> authorizationService.requireDoubtStaff(auth("student@example.test", "ROLE_STUDENT"), 20L));
        authorizationService.requireNotificationOwnerOrAdmin(
                auth("student@example.test", "ROLE_STUDENT"), 30L);
    }

    private User user(Long id, String email) {
        return User.builder().id(id).email(email).role("student").build();
    }

    private Authentication auth(String email, String role) {
        return new UsernamePasswordAuthenticationToken(email, "test",
                List.of(new SimpleGrantedAuthority(role)));
    }
}
