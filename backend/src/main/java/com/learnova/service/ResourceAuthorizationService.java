package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Doubt;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.model.Topic;
import com.learnova.repository.DoubtRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.NotificationRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.QuizRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ResourceAuthorizationService {

    private final UserRepository userRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamRepository examRepository;
    private final DoubtRepository doubtRepository;
    private final SubjectRepository subjectRepository;
    private final NotificationRepository notificationRepository;
    private final QuestionRepository questionRepository;
    private final QuizRepository quizRepository;
    private final TopicRepository topicRepository;
    private final EnrollmentRepository enrollmentRepository;

    public ResourceAuthorizationService(
            UserRepository userRepository,
            ExamAttemptRepository examAttemptRepository,
            ExamRepository examRepository,
            DoubtRepository doubtRepository,
            SubjectRepository subjectRepository,
            NotificationRepository notificationRepository,
            QuestionRepository questionRepository,
            QuizRepository quizRepository,
            TopicRepository topicRepository,
            EnrollmentRepository enrollmentRepository) {
        this.userRepository = userRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examRepository = examRepository;
        this.doubtRepository = doubtRepository;
        this.subjectRepository = subjectRepository;
        this.notificationRepository = notificationRepository;
        this.questionRepository = questionRepository;
        this.quizRepository = quizRepository;
        this.topicRepository = topicRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    public User currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Authenticated user not found"));
    }

    public void requireSelfOrAdmin(Authentication authentication, Long userId) {
        if (isAdmin(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        if (!Objects.equals(user.getId(), userId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireSelfOrStaff(Authentication authentication, Long userId) {
        if (isAdmin(authentication) || isTeacher(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        if (!Objects.equals(user.getId(), userId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public ExamAttempt requireAttemptOwner(Authentication authentication, Long attemptId) {
        ExamAttempt attempt = findAttempt(attemptId);
        if (isAdmin(authentication)) {
            return attempt;
        }
        User user = currentUser(authentication);
        if (!Objects.equals(user.getId(), attempt.getStudentId())) {
            throw new AccessDeniedException("Access denied");
        }
        return attempt;
    }

    public ExamAttempt requireAttemptOwnerOrExamStaff(Authentication authentication, Long attemptId) {
        ExamAttempt attempt = findAttempt(attemptId);
        if (isAdmin(authentication)) {
            return attempt;
        }
        User user = currentUser(authentication);
        if (!Objects.equals(user.getId(), attempt.getStudentId())
                && !(isTeacher(authentication) && canManageExamAttempt(user, attempt))) {
            throw new AccessDeniedException("Access denied");
        }
        return attempt;
    }

    public void requireExamStaff(Authentication authentication, Long examId) {
        if (isAdmin(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        if (!(isTeacher(authentication) && canManageExam(user, examId))) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireNotificationOwnerOrAdmin(Authentication authentication, Long notificationId) {
        var notification = notificationRepository.findById(notificationId)
                .orElseThrow(ResourceNotFoundException::new);
        requireSelfOrAdmin(authentication, notification.getUserId());
    }

    public void requireSubjectStaff(Authentication authentication, Long subjectId) {
        if (isAdmin(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        if (!(isTeacher(authentication) && subjectRepository.findById(subjectId)
                .map(Subject::getTeacherId)
                .filter(teacherId -> Objects.equals(user.getId(), teacherId))
                .isPresent())) {
            throw new AccessDeniedException("Access denied");
        }
    }

    /** Class-associated learning material is not a public directory; standalone subjects remain shared. */
    public Subject requireSubjectReader(Authentication authentication, Long subjectId) {
        User user = currentUser(authentication);
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
        if (subject.getClassId() == null || isAdmin(authentication)) return subject;
        if (isTeacher(authentication) && Objects.equals(user.getId(), subject.getTeacherId())) return subject;
        if (hasRole(authentication, "ROLE_STUDENT")
                && enrollmentRepository.existsByStudentIdAndClassId(user.getId(), subject.getClassId())) return subject;
        throw new AccessDeniedException("Access denied");
    }

    public Topic requireTopicReader(Authentication authentication, Long topicId) {
        Topic topic = topicRepository.findById(topicId).orElseThrow(ResourceNotFoundException::new);
        requireSubjectReader(authentication, topic.getSubjectId());
        return topic;
    }

    public void requireClassStaff(Authentication authentication, Long classId) {
        if (isAdmin(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        boolean assigned = subjectRepository.findByClassId(classId).stream()
                .anyMatch(subject -> Objects.equals(user.getId(), subject.getTeacherId()));
        if (!isTeacher(authentication) || !assigned) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireTopicStaff(Authentication authentication, Long topicId) {
        Topic topic = topicRepository.findById(topicId).orElseThrow(ResourceNotFoundException::new);
        requireSubjectStaff(authentication, topic.getSubjectId());
    }

    public void requireQuizStaff(Authentication authentication, Long quizId) {
        Quiz quiz = quizRepository.findById(quizId).orElseThrow(ResourceNotFoundException::new);
        if (isAdmin(authentication)) {
            return;
        }
        User user = currentUser(authentication);
        boolean ownsQuiz = Objects.equals(user.getId(), quiz.getCreatedBy());
        boolean ownsTopic = quiz.getTopicId() != null
                && topicRepository.findById(quiz.getTopicId())
                .map(Topic::getSubjectId)
                .map(subjectId -> subjectRepository.findById(subjectId)
                        .map(Subject::getTeacherId)
                        .filter(teacherId -> Objects.equals(user.getId(), teacherId))
                        .isPresent())
                .orElse(false);
        if (!isTeacher(authentication) || (quiz.getTopicId() == null ? !ownsQuiz : !ownsTopic)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void requireQuestionStaff(Authentication authentication, Long questionId) {
        Question question = questionRepository.findById(questionId).orElseThrow(ResourceNotFoundException::new);
        if (question.getExamId() != null) {
            requireExamStaff(authentication, question.getExamId());
        } else if (question.getQuizId() != null) {
            requireQuizStaff(authentication, question.getQuizId());
        } else if (question.getSubjectId() != null) {
            requireSubjectStaff(authentication, question.getSubjectId());
        } else if (!isAdmin(authentication)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    public Doubt requireDoubtOwnerOrStaff(Authentication authentication, Long doubtId) {
        Doubt doubt = doubtRepository.findById(doubtId).orElseThrow(ResourceNotFoundException::new);
        if (isAdmin(authentication)) {
            return doubt;
        }
        User user = currentUser(authentication);
        if (!Objects.equals(user.getId(), doubt.getStudentId())
                && !(isTeacher(authentication) && canManageDoubt(user, doubt))) {
            throw new AccessDeniedException("Access denied");
        }
        return doubt;
    }

    public Doubt requireDoubtStaff(Authentication authentication, Long doubtId) {
        Doubt doubt = doubtRepository.findById(doubtId).orElseThrow(ResourceNotFoundException::new);
        if (isAdmin(authentication)) {
            return doubt;
        }
        User user = currentUser(authentication);
        if (!(isTeacher(authentication) && canManageDoubt(user, doubt))) {
            throw new AccessDeniedException("Access denied");
        }
        return doubt;
    }

    private ExamAttempt findAttempt(Long attemptId) {
        return examAttemptRepository.findById(attemptId).orElseThrow(ResourceNotFoundException::new);
    }

    private boolean canManageExam(User user, Long examId) {
        return examRepository.findById(examId)
                .map(exam -> canManageExam(user, exam))
                .orElse(false);
    }

    private boolean canManageExam(User user, Exam exam) {
        if (exam.getSubjectId() == null) return Objects.equals(user.getId(), exam.getCreatedBy());
        return subjectRepository.findById(exam.getSubjectId())
                .map(Subject::getTeacherId)
                .filter(teacherId -> Objects.equals(user.getId(), teacherId))
                .isPresent();
    }

    private boolean canManageExamAttempt(User teacher, ExamAttempt attempt) {
        return examRepository.findById(attempt.getExamId()).filter(exam -> canManageExam(teacher, exam))
                .map(exam -> exam.getSubjectId() == null || subjectRepository.findById(exam.getSubjectId())
                        .map(subject -> subject.getClassId() == null || enrollmentRepository
                                .existsByStudentIdAndClassId(attempt.getStudentId(), subject.getClassId()))
                        .orElse(false))
                .orElse(false);
    }

    private boolean canManageDoubt(User user, Doubt doubt) {
        if (doubt.getSubjectId() == null) {
            return false;
        }
        return subjectRepository.findById(doubt.getSubjectId())
                .filter(subject -> Objects.equals(user.getId(), subject.getTeacherId())
                        && subject.getClassId() != null && enrollmentRepository
                        .existsByStudentIdAndClassId(doubt.getStudentId(), subject.getClassId()))
                .isPresent();
    }

    private boolean isAdmin(Authentication authentication) {
        return hasRole(authentication, "ROLE_ADMIN");
    }

    private boolean isTeacher(Authentication authentication) {
        return hasRole(authentication, "ROLE_TEACHER");
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }
}
