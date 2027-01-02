package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.model.User;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.repository.AcademicResponseCacheRepository;
import com.learnova.repository.AcademicAnswerFeedbackRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.service.AcademicResponseCache;
import com.learnova.service.AcademicAnswerFeedbackService;
import com.learnova.service.CurriculumService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AcademicAnswerFeedbackIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired ExamRepository exams;
    @Autowired ExamAttemptRepository attempts;
    @Autowired AcademicResponseCacheRepository entries;
    @Autowired AcademicAnswerFeedbackRepository votes;
    @Autowired AcademicResponseCache cache;
    @Autowired AcademicAnswerFeedbackService feedback;

    @Test
    void studentBoundReceiptDedupeAndThreeReportsWithholdExactAndEquivalentCache() throws Exception {
        var first = learner("student");
        var second = learner("student");
        var third = learner("student");
        var teacher = learner("teacher");
        String topic = "feedback".concat(UUID.randomUUID().toString().replace("-", ""));
        var source = new CurriculumService.Chapter(topic, 8, "Science", topic, "Plants use light.",
                List.of("chlorophyll"), "Plants convert light to chemical energy.", List.of(), List.of());
        var key = cache.prepare("Explain photosynthesis.", 8, "Science", topic, null, false, false, true, List.of(source)).orElseThrow();
        var equivalent = cache.prepare("What is photosynthesis?", 8, "Science", topic, null, false, false, true, List.of(source)).orElseThrow();
        var saved = cache.remember(key, "Photosynthesis converts light into chemical energy.").orElseThrow();
        try {
            String firstReceipt = receipt(first, saved);
            String secondReceipt = receipt(second, saved);
            String thirdReceipt = receipt(third, saved);
            assertNotEquals(firstReceipt, secondReceipt);
            assertFalse(firstReceipt.contains(first.getEmail()));
            String path = "/api/ai/feedback";
            String negative = json.writeValueAsString(Map.of("receipt", firstReceipt, "helpful", false));
            mvc.perform(post(path).with(IsolatedMockClient.address()).contentType(MediaType.APPLICATION_JSON).content(negative))
                    .andExpect(status().isUnauthorized());
            mvc.perform(post(path).with(IsolatedMockClient.address()).with(user(teacher.getEmail()).roles("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON).content(negative)).andExpect(status().isForbidden());
            mvc.perform(post(path).with(IsolatedMockClient.address()).with(user(second.getEmail()).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(negative)).andExpect(status().isBadRequest());
            String altered = firstReceipt.substring(0, firstReceipt.length() - 1) + (firstReceipt.endsWith("0") ? "1" : "0");
            vote(first, altered, true, 400);
            var exam = exams.saveAndFlush(Exam.builder().title("Feedback integrity").durationMinutes(30).status("active").build());
            var attempt = ExamAttempt.builder().examId(exam.getId()).studentId(first.getId()).status("in_progress").build();
            attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(20));
            var persisted = attempts.saveAndFlush(attempt);
            try {
                vote(first, firstReceipt, false, 403);
            } finally {
                attempts.deleteById(persisted.getId());
                exams.deleteById(exam.getId());
            }
            assertEquals(0, votes.countByCacheEntry_Id(saved.entryId()));
            vote(first, firstReceipt, false, 200);
            vote(first, firstReceipt, true, 200)
                    .andExpect(jsonPath("$.helpful").value(false));
            assertEquals(1, votes.countByCacheEntry_Id(saved.entryId()));
            assertFalse(cache.lookupResult(key).heldForReview());
            vote(second, secondReceipt, false, 200);
            assertEquals(saved.text(), cache.lookup(equivalent).orElseThrow());
            vote(third, thirdReceipt, false, 200);
            assertEquals(3, votes.countByCacheEntry_Id(saved.entryId()));
            assertTrue(cache.lookupResult(key).heldForReview());
            assertTrue(cache.lookupResult(equivalent).heldForReview());
            assertTrue(cache.lookup(key).isEmpty());
            assertTrue(cache.remember(key, "A new answer cannot silently replace a held one.").isEmpty());
        } finally {
            entries.deleteById(saved.entryId());
            assertEquals(0, votes.countByCacheEntry_Id(saved.entryId())); // FK cascade, no indefinite orphan feedback
            users.deleteAll(List.of(first, second, third, teacher));
        }
    }

    private User learner(String role) {
        return users.saveAndFlush(User.builder().email("feedback-" + UUID.randomUUID() + "@example.test")
                .fullName("Synthetic feedback learner").role(role).isActive(true).build());
    }

    private String receipt(User user, AcademicResponseCache.CachedAnswer answer) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))));
        SecurityContextHolder.setContext(context);
        try {
            return feedback.receiptFor(answer);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private org.springframework.test.web.servlet.ResultActions vote(User user, String receipt, boolean helpful, int status) throws Exception {
        return mvc.perform(post("/api/ai/feedback").with(IsolatedMockClient.address()).with(user(user.getEmail()).roles("STUDENT"))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("receipt", receipt, "helpful", helpful))))
                .andExpect(status().is(status));
    }
}
