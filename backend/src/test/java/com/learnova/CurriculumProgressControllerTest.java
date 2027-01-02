package com.learnova;

import com.learnova.model.User;
import com.learnova.repository.CurriculumProgressRepository;
import com.learnova.repository.UserRepository;
import com.learnova.service.CurriculumService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CurriculumProgressControllerTest {
    private static final String PATH = "/api/curriculum/progress";
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CurriculumProgressRepository progress;
    @Autowired CurriculumService curriculum;
    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    @Test void completionAndSelfAssessmentsPersistWithoutChangingAnotherStudentsRecords() throws Exception {
        User first = makeUser("student");
        User second = makeUser("student");
        var chapter = chapter();
        String path = PATH + "/" + chapter.id();
        int count = chapter.practice().size();
        int correct = Math.max(0, count - 1);

        perform(get(PATH).with(asStudent(first))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        perform(put(path).with(asStudent(first)).contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.attempts").value(0)).andExpect(jsonPath("$.assessmentMode").value("self_assessed"))
                .andExpect(jsonPath("$.studentId").doesNotExist());
        var beforeRepeat = progress.findByStudentIdAndChapterId(first.getId(), chapter.id()).orElseThrow().getUpdatedAt();
        perform(put(path).with(asStudent(first)).contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true));
        assertEquals(beforeRepeat, progress.findByStudentIdAndChapterId(first.getId(), chapter.id()).orElseThrow().getUpdatedAt());

        // Cumulative self-report, not an automatic completion or verified exam result.
        for (int attempt = 1; attempt <= 2; attempt++) {
            perform(post(path + "/practice").with(asStudent(first)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correctAnswers\":" + correct + ",\"totalQuestions\":" + count + "}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(true))
                    .andExpect(jsonPath("$.attempts").value(attempt))
                    .andExpect(jsonPath("$.correctAnswers").value(correct * attempt))
                    .andExpect(jsonPath("$.totalQuestions").value(count * attempt))
                    .andExpect(jsonPath("$.assessmentMode").value("self_assessed"));
        }
        perform(put(path).with(asStudent(first)).contentType(MediaType.APPLICATION_JSON).content("{\"completed\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.attempts").value(2));
        perform(get(PATH).with(asStudent(first))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].chapterId").value(chapter.id()))
                .andExpect(jsonPath("$[0].updatedAt").exists());
        perform(get(PATH).with(asStudent(second))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        perform(post(path + "/practice").with(asStudent(second)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correctAnswers\":0,\"totalQuestions\":" + count + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.completed").value(false))
                .andExpect(jsonPath("$.attempts").value(1));
        assertEquals(2, progress.findByStudentIdAndChapterId(first.getId(), chapter.id()).orElseThrow().getAttempts());
        assertEquals(1, progress.findByStudentIdAndChapterId(second.getId(), chapter.id()).orElseThrow().getAttempts());
    }

    @Test void rejectsUnknownChaptersUnverifiedCountsAndPayloadCoercionWithoutRecordingProgress() throws Exception {
        User student = makeUser("student");
        var chapter = chapter();
        String path = PATH + "/" + chapter.id();
        int count = chapter.practice().size();
        perform(put(PATH + "/unknown-chapter-123456").with(asStudent(student)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}")).andExpect(status().isNotFound());
        perform(post(PATH + "/unknown-chapter-123456/practice").with(asStudent(student)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correctAnswers\":0,\"totalQuestions\":1}")).andExpect(status().isNotFound());
        for (String invalid : new String[]{"{\"completed\":\"true\"}", "{\"completed\":null}", "{\"completed\":true,\"studentId\":12}"}) {
            perform(put(path).with(asStudent(student)).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        for (String invalid : new String[]{
                "{\"correctAnswers\":0,\"totalQuestions\":0}",
                "{\"correctAnswers\":-1,\"totalQuestions\":" + count + "}",
                "{\"correctAnswers\":" + (count + 1) + ",\"totalQuestions\":" + count + "}",
                "{\"correctAnswers\":0,\"totalQuestions\":" + (count + 1) + "}",
                "{\"correctAnswers\":\"1\",\"totalQuestions\":" + count + "}",
                "{\"correctAnswers\":0.5,\"totalQuestions\":" + count + "}",
                "{\"correctAnswers\":0,\"totalQuestions\":9999999999999999999999}"}) {
            perform(post(path + "/practice").with(asStudent(student)).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(progress.findByStudentIdOrderByUpdatedAtDescChapterIdAsc(student.getId()).isEmpty());
    }

    @Test void endpointsRequireAnAuthenticatedActiveStudentRatherThanStaff() throws Exception {
        String path = PATH + "/" + chapter().id();
        perform(get(PATH)).andExpect(status().isUnauthorized());
        perform(put(path).contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}")).andExpect(status().isUnauthorized());
        for (String role : new String[]{"teacher","admin"}) {
            User staff = makeUser(role);
            RequestPostProcessor actor = user(staff.getEmail()).roles(role.toUpperCase(java.util.Locale.ROOT));
            perform(get(PATH).with(actor)).andExpect(status().isForbidden());
            perform(put(path).with(actor).contentType(MediaType.APPLICATION_JSON).content("{\"completed\":true}"))
                    .andExpect(status().isForbidden());
            perform(post(path + "/practice").with(actor).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correctAnswers\":0,\"totalQuestions\":1}")).andExpect(status().isForbidden());
        }
    }

    @Test void practiceAttemptCountIsBounded() throws Exception {
        User student = makeUser("student");
        var chapter = chapter();
        var record = new com.learnova.model.CurriculumProgress(student.getId(), chapter.id());
        int count = chapter.practice().size();
        for (int i = 0; i < 1000; i++) record.recordPractice(0, count);
        progress.saveAndFlush(record);
        perform(post(PATH + "/" + chapter.id() + "/practice").with(asStudent(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correctAnswers\":0,\"totalQuestions\":" + count + "}"))
                .andExpect(status().isConflict());
        assertEquals(1000, progress.findByStudentIdAndChapterId(student.getId(), chapter.id()).orElseThrow().getAttempts());
    }

    private CurriculumService.Chapter chapter() {
        return curriculum.list(null, null, null, 0, 100).content().stream().map(item -> curriculum.get(item.id()))
                .filter(item -> !item.practice().isEmpty()).findFirst().orElseThrow();
    }

    private User makeUser(String role) {
        return users.saveAndFlush(User.builder().email("curriculum-progress-" + UUID.randomUUID() + "@example.test")
                .fullName("Curriculum Progress Test").role(role).isActive(true).build());
    }

    private RequestPostProcessor asStudent(User student) { return user(student.getEmail()).roles("STUDENT"); }
    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }
}
