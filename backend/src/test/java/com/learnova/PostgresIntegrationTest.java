package com.learnova;

import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
class PostgresIntegrationTest {

    @Container
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("skillnex")
                    .withUsername("skillnex")
                    .withPassword("integration-test-password");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("jwt.secret", () -> "testcontainers-signing-key-that-is-at-least-thirty-two-bytes");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private com.learnova.service.CurriculumService curriculum;

    @Test
    void migratesEmptyPostgresValidatesSchemaAndCompletesExamFlow() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = TRUE", Integer.class);
        Integer usersTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = current_schema() AND table_name = 'users'",
                Integer.class);
        assertThat(appliedMigrations).isEqualTo(13);
        assertThat(usersTableCount).isEqualTo(1);

        User teacher = userRepository.save(User.builder()
                .email("teacher-integration@example.test")
                .fullName("Integration Teacher")
                .role("teacher")
                .passwordHash(passwordEncoder.encode("teacher-password-123"))
                .isActive(true)
                .build());
        Subject subject = subjectRepository.save(Subject.builder()
                .name("Integration Science")
                .teacherId(teacher.getId())
                .build());

        ResponseEntity<Map> signup = restTemplate.postForEntity(
                "/api/auth/register",
                Map.of(
                        "fullName", "Integration Student",
                        "email", "student-integration@example.test",
                        "password", "student-password-123",
                        "role", "student", "ageConfirmed", true),
                Map.class);
        assertThat(signup.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String studentToken = login("student-integration@example.test", "student-password-123");
        String teacherToken = login("teacher-integration@example.test", "teacher-password-123");

        ResponseEntity<Map> examResponse = post(
                "/api/exams",
                teacherToken,
                Map.of(
                        "subjectId", subject.getId(),
                        "title", "PostgreSQL Integration Exam",
                        "durationMinutes", 30,
                        "totalMarks", 2,
                        "isProctored", false),
                Map.class);
        assertThat(examResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long examId = number(examResponse.getBody(), "id");
        assertThat(examResponse.getBody()).containsEntry("status", "draft");

        ResponseEntity<Map> questionResponse = post(
                "/api/questions",
                teacherToken,
                Map.of(
                        "examId", examId,
                        "subjectId", subject.getId(),
                        "questionText", "Which database is running?",
                        "optionA", "PostgreSQL",
                        "optionB", "SQLite",
                        "correctOption", "A",
                        "marks", 2),
                Map.class);
        assertThat(questionResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long questionId = number(questionResponse.getBody(), "id");
        assertThat(post("/api/exams/" + examId + "/start", studentToken, Map.of(), Map.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        var published = post("/api/exams/" + examId + "/publish", teacherToken, Map.of(), Map.class);
        assertThat(published.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(published.getBody()).containsEntry("status", "active").containsEntry("totalMarks", 2);

        ResponseEntity<Map> attemptResponse = post(
                "/api/exams/" + examId + "/start", studentToken, Map.of(), Map.class);
        assertThat(attemptResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long attemptId = number(attemptResponse.getBody(), "id");
        assertThat(attemptResponse.getBody()).containsEntry("status", "in_progress");
        assertThat(attemptResponse.getBody().get("deadlineAt")).isNotNull();
        ResponseEntity<Map> resumed = post(
                "/api/exams/" + examId + "/start", studentToken, Map.of(), Map.class);
        assertThat(resumed.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(number(resumed.getBody(), "id")).isEqualTo(attemptId);
        var firstDeadline = java.time.LocalDateTime.parse((String) attemptResponse.getBody().get("deadlineAt"));
        var resumedDeadline = java.time.LocalDateTime.parse((String) resumed.getBody().get("deadlineAt"));
        // PostgreSQL rounds timestamps to microsecond precision.
        assertThat(java.time.Duration.between(firstDeadline, resumedDeadline).abs().toMillis()).isLessThan(1);

        ResponseEntity<Map> submitResponse = post(
                "/api/exams/attempts/" + attemptId + "/submit",
                studentToken,
                Map.of("answers", Map.of(questionId.toString(), "A")),
                Map.class);
        assertThat(submitResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(submitResponse.getBody()).containsEntry("score", 2);
        assertThat(submitResponse.getBody()).containsEntry("status", "completed");

        ResponseEntity<Map> resultResponse = restTemplate.exchange(
                "/api/exams/attempts/" + attemptId + "/result",
                HttpMethod.GET,
                authorized(studentToken),
                Map.class);
        assertThat(resultResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resultResponse.getBody()).containsEntry("score", 2);
        assertThat(resultResponse.getBody()).containsEntry("totalMarks", 2);
        assertThat(resultResponse.getBody()).containsEntry("status", "completed");
        var review = (java.util.List<?>) resultResponse.getBody().get("reviewItems");
        assertThat(review).hasSize(1);
        assertThat(((Map<?, ?>) review.getFirst()).get("studentAnswer")).isEqualTo("A");
        assertThat(((Map<?, ?>) review.getFirst()).get("correctAnswer")).isEqualTo("A");

        var chapter = curriculum.list(null, null, null, 0, 100).content().stream()
                .map(item -> curriculum.get(item.id())).filter(item -> !item.practice().isEmpty()).findFirst().orElseThrow();
        String progressPath = "/api/curriculum/progress/" + chapter.id();
        ResponseEntity<Map> completion = restTemplate.exchange(progressPath, HttpMethod.PUT,
                authorized(studentToken, Map.of("completed", true)), Map.class);
        assertThat(completion.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(completion.getBody()).containsEntry("completed", true);
        ResponseEntity<Map> practice = post(progressPath + "/practice", studentToken,
                Map.of("correctAnswers", 1, "totalQuestions", chapter.practice().size()), Map.class);
        assertThat(practice.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(practice.getBody()).containsEntry("attempts", 1).containsEntry("assessmentMode", "self_assessed");
        ResponseEntity<java.util.List> persisted = restTemplate.exchange("/api/curriculum/progress", HttpMethod.GET,
                authorized(studentToken), java.util.List.class);
        assertThat(persisted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(persisted.getBody()).hasSize(1);
        Map<?, ?> savedProgress = (Map<?, ?>) persisted.getBody().getFirst();
        assertThat(savedProgress.get("chapterId")).isEqualTo(chapter.id());
        assertThat(savedProgress.get("completed")).isEqualTo(true);
        assertThat(savedProgress.get("totalQuestions")).isEqualTo(chapter.practice().size());
    }

    private String login(String email, String password) {
        ResponseEntity<Map> response = restTemplate.postForEntity(
                "/api/auth/login",
                Map.of("email", email, "password", password),
                Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) response.getBody().get("token");
    }

    private <T> ResponseEntity<T> post(String path, String token, Object body, Class<T> responseType) {
        return restTemplate.postForEntity(path, authorized(token, body), responseType);
    }

    private HttpEntity<Object> authorized(String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private HttpEntity<Void> authorized(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private Long number(Map<?, ?> body, String key) {
        return ((Number) body.get(key)).longValue();
    }
}
