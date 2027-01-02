package com.learnova;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.ClassAnnouncementRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassAnnouncementControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired ClassAnnouncementRepository announcements;
    @Autowired SubjectRepository subjects;
    @Autowired EnrollmentRepository enrollments;
    @Autowired ObjectMapper mapper;
    private final RequestPostProcessor address = IsolatedMockClient.address();

    @Test
    void publicationIsIdempotentScopedAndWithdrawableWithoutLeakingAccountIdentifiers() throws Exception {
        User teacher = makeUser("teacher");
        User peer = makeUser("teacher");
        User outsider = makeUser("teacher");
        User learner = makeUser("student");
        User foreignLearner = makeUser("student");
        User admin = makeUser("admin");
        ClassEntity own = makeClass("Assigned announcements");
        ClassEntity other = makeClass("Other announcements");
        assign(teacher, own); assign(peer, own); assign(outsider, other);
        enroll(learner, own); enroll(foreignLearner, other);
        String dueToday = LocalDate.now(ZoneId.of("Asia/Kolkata")).toString();
        String key = UUID.randomUUID().toString();
        String payload = payload(own.getId(), key, "Revision notice", "Please revise the chapter.", dueToday);

        perform(get("/api/class-announcements/classes").with(as(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id", hasItem(own.getId().intValue())))
                .andExpect(jsonPath("$[*].id", not(hasItem(other.getId().intValue()))));

        String body = perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Revision notice"))
                .andExpect(jsonPath("$.deadlineStatus").value("DUE_TODAY"))
                .andExpect(jsonPath("$.canWithdraw").value(true))
                .andExpect(jsonPath("$.authorId").doesNotExist())
                .andExpect(jsonPath("$.requestKey").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();

        perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON)
                .content(payload(own.getId(), key, "Changed", "Different notice", dueToday)))
                .andExpect(status().isConflict());

        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].canWithdraw").value(false));
        perform(get("/api/class-announcements").with(as(foreignLearner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/class-announcements").param("classId", own.getId().toString()).with(as(outsider)))
                .andExpect(status().isForbidden());
        perform(post("/api/class-announcements").with(as(outsider)).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        perform(post("/api/class-announcements").with(as(learner)).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isForbidden());
        perform(get("/api/class-announcements").with(as(admin))).andExpect(status().isForbidden());
        perform(put("/api/class-announcements/{id}/withdraw", id).with(as(peer))).andExpect(status().isForbidden());
        perform(put("/api/class-announcements/{id}/withdraw", id).with(as(learner))).andExpect(status().isForbidden());

        var withdrawn = perform(put("/api/class-announcements/{id}/withdraw", id).with(as(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.deadlineStatus").value("WITHDRAWN"))
                .andExpect(jsonPath("$.canWithdraw").value(false)).andReturn().getResponse().getContentAsString();
        var replay = perform(put("/api/class-announcements/{id}/withdraw", id).with(as(teacher)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals(mapper.readTree(withdrawn).get("withdrawnAt").asText(), mapper.readTree(replay).get("withdrawnAt").asText());
        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/class-announcements").with(as(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].deadlineStatus").value("WITHDRAWN"));
    }

    @Test
    void invalidDateLengthAndPagingAreRejectedAndAssignmentRevocationDeniesAccess() throws Exception {
        User teacher = makeUser("teacher");
        ClassEntity own = makeClass("Dates");
        Subject assignment = assign(teacher, own);
        String key = UUID.randomUUID().toString();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        for (String dueDate : new String[]{today.minusDays(1).toString(), today.plusDays(366).toString()}) {
            perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON)
                    .content(payload(own.getId(), key, "Title", "Body", dueDate)))
                    .andExpect(status().isBadRequest());
        }
        perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON)
                .content(payload(own.getId(), key, "x".repeat(121), "Body", today.toString())))
                .andExpect(status().isBadRequest());
        perform(get("/api/class-announcements").param("size", "51").with(as(teacher))).andExpect(status().isBadRequest());
        String valid = perform(post("/api/class-announcements").with(as(teacher)).contentType(MediaType.APPLICATION_JSON)
                .content(payload(own.getId(), key, "Valid notice", "Body", today.plusDays(1).toString())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.deadlineStatus").value("UPCOMING"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(valid).get("id").asLong();
        subjects.delete(assignment);
        subjects.flush();
        perform(put("/api/class-announcements/{id}/withdraw", id).with(as(teacher))).andExpect(status().isForbidden());
        perform(get("/api/class-announcements").with(as(teacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void hidesHistoricalNoticesAfterAuthorDeactivationOrLastClassAssignmentRevocation() throws Exception {
        User author = makeUser("teacher");
        User peer = makeUser("teacher");
        User learner = makeUser("student");
        ClassEntity group = makeClass("Announcement authority");
        Subject assignment = assign(author, group);
        assign(peer, group);
        enroll(learner, group);
        String noticePayload = payload(group.getId(), UUID.randomUUID().toString(), "Study review",
                "Revise the assigned chapter.", LocalDate.now(ZoneId.of("Asia/Kolkata")).toString());
        String published = perform(post("/api/class-announcements").with(as(author))
                .contentType(MediaType.APPLICATION_JSON).content(noticePayload))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(published).get("id").asLong();

        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        perform(get("/api/class-announcements").with(as(peer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));

        author.setIsActive(false);
        users.saveAndFlush(author);
        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/class-announcements").with(as(peer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        org.junit.jupiter.api.Assertions.assertNull(announcements.findById(id).orElseThrow().getWithdrawnAt());

        author.setIsActive(true);
        users.saveAndFlush(author);
        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        subjects.delete(assignment);
        subjects.flush();
        perform(get("/api/class-announcements").with(as(learner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/class-announcements").with(as(peer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(get("/api/class-announcements").with(as(author)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        perform(put("/api/class-announcements/{id}/withdraw", id).with(as(author)))
                .andExpect(status().isForbidden());
        assertEquals("Study review", announcements.findById(id).orElseThrow().getTitle());
        org.junit.jupiter.api.Assertions.assertNull(announcements.findById(id).orElseThrow().getWithdrawnAt());
    }

    private String payload(Long classId, String key, String title, String text, String date) {
        return """
                {"classId":%d,"requestId":"%s","title":"%s","body":"%s","dueDate":"%s"}
                """.formatted(classId, key, title, text, date);
    }
    private User makeUser(String role) {
        return users.save(User.builder().email(UUID.randomUUID() + "@example.test").fullName("Synthetic " + role)
                .role(role).isActive(true).passwordHash("test-password-hash").build());
    }
    private ClassEntity makeClass(String title) { return classes.save(ClassEntity.builder().name(title).build()); }
    private Subject assign(User teacher, ClassEntity group) {
        return subjects.save(Subject.builder().name("Synthetic subject").classId(group.getId()).teacherId(teacher.getId()).build());
    }
    private void enroll(User student, ClassEntity group) {
        enrollments.save(Enrollment.builder().studentId(student.getId()).classId(group.getId()).build());
    }
    private RequestPostProcessor as(User actor) { return user(actor.getEmail()).roles(actor.getRole().toUpperCase(Locale.ROOT)); }
    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception { return mvc.perform(request.with(address)); }
}
