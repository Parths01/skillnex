package com.learnova.controller;

import com.learnova.dto.CreateQuizRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.service.QuizService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;
import com.learnova.dto.SubmitExamAttemptRequest;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quizzes")
@SecurityRequirement(name = "bearerAuth")
public class QuizController {

    private final QuizService quizService;
    private final ResourceAuthorizationService authorizationService;

    public QuizController(QuizService quizService, ResourceAuthorizationService authorizationService) {
        this.quizService = quizService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    public ResponseEntity<Quiz> create(
            @Valid @RequestBody CreateQuizRequest request, Authentication authentication) {
        authorizationService.requireTopicStaff(authentication, request.topicId());
        var user = authorizationService.currentUser(authentication);
        Long subjectId = authorizationService.requireTopicReader(authentication, request.topicId()).getSubjectId();
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.createDraft(request, user.getId(), subjectId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Quiz> update(@PathVariable Long id, @Valid @RequestBody CreateQuizRequest request, Authentication authentication) {
        authorizationService.requireQuizStaff(authentication, id);
        authorizationService.requireTopicStaff(authentication, request.topicId());
        Long subjectId = authorizationService.requireTopicReader(authentication, request.topicId()).getSubjectId();
        return ResponseEntity.ok(quizService.updateDraft(id, request, subjectId));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<Quiz> publish(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireQuizStaff(authentication, id);
        return ResponseEntity.ok(quizService.publish(id));
    }

    @GetMapping("/manage")
    public ResponseEntity<Page<Quiz>> manage(Authentication authentication, Pageable pageable) {
        if (!hasRole(authentication, "TEACHER")) throw new AccessDeniedException("Teacher quiz management only");
        return ResponseEntity.ok(quizService.findTeacherVisible(authorizationService.currentUser(authentication).getId(), pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Quiz> get(@PathVariable Long id, Authentication authentication) {
        Quiz quiz = quizService.getById(id).orElseThrow(ResourceNotFoundException::new);
        requireReader(quiz, authentication);
        return ResponseEntity.ok(quiz);
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<Map<String, Object>>> getQuestions(@PathVariable Long id, Authentication authentication) {
        Quiz quiz = quizService.getById(id).orElseThrow(ResourceNotFoundException::new);
        requireReader(quiz, authentication);
        boolean student = hasRole(authentication, "STUDENT");
        List<Map<String, Object>> questions = quizService.getQuestionsForQuiz(id).stream()
                .map(question -> {
                    Map<String, Object> item = questionResponse(question);
                    if (!student) item.put("correctOption", question.getCorrectOption());
                    return item;
                }).toList();
        return ResponseEntity.ok(questions);
    }

    @GetMapping("/topic/{topicId}")
    public ResponseEntity<List<Quiz>> getByTopic(@PathVariable Long topicId, Authentication authentication) {
        authorizationService.requireTopicReader(authentication, topicId);
        if (!hasRole(authentication, "STUDENT")) authorizationService.requireTopicStaff(authentication, topicId);
        var quizzes = quizService.getByTopicId(topicId);
        return ResponseEntity.ok(hasRole(authentication, "STUDENT")
                ? quizzes.stream().filter(q -> Boolean.TRUE.equals(q.getIsActive())).toList()
                : quizzes);
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Map<String, Object>> submit(@PathVariable Long id, @Valid @RequestBody SubmitExamAttemptRequest request,
                                                      Authentication authentication) {
        if (!hasRole(authentication, "STUDENT")) throw new AccessDeniedException("Only learners can submit practice quizzes");
        Quiz quiz = quizService.getById(id).orElseThrow(ResourceNotFoundException::new);
        requireReader(quiz, authentication);
        if (request.getAnswers().size() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many answers");
        return ResponseEntity.ok(quizService.submitQuiz(id, request.getAnswers()));
    }

    private void requireReader(Quiz quiz, Authentication auth) {
        if (hasRole(auth, "STUDENT")) {
            if (!Boolean.TRUE.equals(quiz.getIsActive())) throw new ResourceNotFoundException();
            authorizationService.requireTopicReader(auth, quiz.getTopicId());
        } else {
            authorizationService.requireQuizStaff(auth, quiz.getId());
        }
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    private Map<String, Object> questionResponse(Question question) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", question.getId());
        item.put("quizId", question.getQuizId());
        item.put("questionText", question.getQuestionText());
        item.put("optionA", question.getOptionA());
        item.put("optionB", question.getOptionB());
        item.put("optionC", question.getOptionC());
        item.put("optionD", question.getOptionD());
        item.put("marks", question.getMarks());
        return item;
    }
}
