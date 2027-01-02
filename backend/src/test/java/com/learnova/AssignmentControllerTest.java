package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.model.*;
import com.learnova.repository.*;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AssignmentControllerTest {
    private static final String PATH = "/api/assignments";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired EnrollmentRepository enrollments;
    @Autowired AssignmentRepository assignments;
    @Autowired AssignmentSubmissionRepository submissions;
    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    @Test void teacherPublishesOwnedHomeworkAndEnrolledLearnersSubmitAndReceiveOnlyTheirOwnFeedback() throws Exception {
        User teacher = makeUser("teacher");
        User otherTeacher = makeUser("teacher");
        User student = makeUser("student");
        User peer = makeUser("student");
        User outsider = makeUser("student");
        var cls = makeClass();
        var subject = makeSubject(cls, teacher);
        enroll(student, cls); enroll(peer, cls);
        Long id = create(teacher, cls, subject);
        String path = PATH + "/" + id;

        perform(get(PATH).with(as(student))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(path).with(as(student))).andExpect(status().isForbidden());
        perform(put(path).with(as(otherTeacher)).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("title", "Blocked", "instructions", "Blocked", "dueAt", future(), "maxMarks", 20))))
                .andExpect(status().isForbidden());
        perform(post(path + "/publish").with(as(teacher))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        perform(post(path + "/publish").with(as(teacher))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PUBLISHED"));
        perform(get(PATH).with(as(student))).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(id));
        perform(get(PATH).with(as(outsider))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(path).with(as(outsider))).andExpect(status().isForbidden());
        perform(post(path + "/submit").with(as(outsider)).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Not enrolled\"}"))
                .andExpect(status().isForbidden());
        String body = "{\"text\":\"My completed homework\"}";
        String result = perform(post(path + "/submit").with(as(student)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value("My completed homework"))
                .andReturn().getResponse().getContentAsString();
        long submissionId = json.readTree(result).get("id").asLong();
        perform(post(path + "/submit").with(as(student)).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(submissionId));
        assertEquals(1, submissions.countByAssignmentId(id));
        perform(post(path + "/submit").with(as(student)).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Replacement\"}"))
                .andExpect(status().isConflict());
        perform(get(path + "/submissions").with(as(student))).andExpect(status().isForbidden());
        perform(get(path + "/submissions").with(as(otherTeacher))).andExpect(status().isForbidden());
        perform(get(path + "/submissions").with(as(teacher))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1)).andExpect(jsonPath("$.items[0].text").value("My completed homework"));
        String grade = path + "/submissions/" + submissionId + "/grade";
        perform(put(grade).with(as(student)).contentType(MediaType.APPLICATION_JSON).content("{\"score\":20}"))
                .andExpect(status().isForbidden());
        perform(put(grade).with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content("{\"score\":21}"))
                .andExpect(status().isBadRequest());
        perform(put(grade).with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content("{\"score\":18,\"feedback\":\"Strong explanation\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.score").value(18));
        perform(get(path).with(as(student))).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownSubmission.score").value(18))
                .andExpect(jsonPath("$.ownSubmission.feedback").value("Strong explanation"));
        perform(get(path).with(as(peer))).andExpect(status().isOk())
                .andExpect(jsonPath("$.ownSubmission").doesNotExist());
        perform(get(PATH).with(as(outsider))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test void serverEnforcesDeadlineAndClassSubjectAssignmentOwnership() throws Exception {
        User teacher = makeUser("teacher"), other = makeUser("teacher"), student = makeUser("student");
        var cls = makeClass(); var subject = makeSubject(cls, teacher); enroll(student, cls);
        perform(post(PATH).with(as(other)).contentType(MediaType.APPLICATION_JSON).content(payload(cls, subject, future())))
                .andExpect(status().isForbidden());
        perform(post(PATH).with(as(student)).contentType(MediaType.APPLICATION_JSON).content(payload(cls, subject, future())))
                .andExpect(status().isForbidden());
        perform(post(PATH).with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content(payload(cls, subject, Instant.now().minusSeconds(60).toString())))
                .andExpect(status().isBadRequest());
        Assignment draft = assignments.saveAndFlush(new Assignment(teacher.getId(), cls.getId(), subject.getId(), "Late draft", "Study", LocalDateTime.now(ZoneOffset.UTC).minusMinutes(1), 20));
        perform(post(PATH + "/" + draft.getId() + "/publish").with(as(teacher))).andExpect(status().isConflict());
        draft.publish(LocalDateTime.now(ZoneOffset.UTC).minusHours(1));
        assignments.saveAndFlush(draft);
        perform(post(PATH + "/" + draft.getId() + "/submit").with(as(student)).contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"Late submission\"}"))
                .andExpect(status().isConflict());
        assertEquals(0, submissions.countByAssignmentId(draft.getId()));
    }

    @Test void revokedEnrollmentOrInactiveLearnerHidesPrivateSubmissionAndRejectsTeacherGrade() throws Exception {
        User teacher = makeUser("teacher"), revoked = makeUser("student"), inactive = makeUser("student");
        var cls = makeClass(); var subject = makeSubject(cls, teacher); enroll(revoked, cls); enroll(inactive, cls);
        Long id = create(teacher, cls, subject);
        String path = PATH + "/" + id;
        perform(post(path + "/publish").with(as(teacher))).andExpect(status().isOk());
        for (User learner : java.util.List.of(revoked, inactive)) {
            perform(post(path + "/submit").with(as(learner)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"Private learner submission\"}")).andExpect(status().isOk());
        }
        perform(get(path + "/submissions").with(as(teacher))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2));
        Long revokedSubmission = submissions.findByAssignmentIdAndStudentId(id, revoked.getId()).orElseThrow().getId();
        Long inactiveSubmission = submissions.findByAssignmentIdAndStudentId(id, inactive.getId()).orElseThrow().getId();
        enrollments.delete(enrollments.findByStudentIdAndClassId(revoked.getId(), cls.getId()).orElseThrow());
        enrollments.flush();
        inactive.setIsActive(false); users.saveAndFlush(inactive);

        perform(get(path).with(as(teacher))).andExpect(status().isOk()).andExpect(jsonPath("$.submissionCount").value(0));
        perform(get(path + "/submissions").with(as(teacher))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));
        for (Long submissionId : java.util.List.of(revokedSubmission, inactiveSubmission)) {
            perform(put(path + "/submissions/" + submissionId + "/grade").with(as(teacher))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"score\":18,\"feedback\":\"Private feedback\"}"))
                    .andExpect(status().isForbidden());
            assertNull(submissions.findById(submissionId).orElseThrow().getScore());
        }
        perform(get(path).with(as(revoked))).andExpect(status().isForbidden());
        assertEquals(2, submissions.countByAssignmentId(id)); // never delete previously submitted work
    }

    @Test void assignmentsAreNoLongerVisibleWhenSubjectIsReassignedOrTeacherDeactivated() throws Exception {
        User teacher = makeUser("teacher"), other = makeUser("teacher"), student = makeUser("student");
        var cls = makeClass(); var subject = makeSubject(cls, teacher); enroll(student, cls);
        Long id = create(teacher, cls, subject);
        perform(post(PATH + "/" + id + "/publish").with(as(teacher))).andExpect(status().isOk());
        teacher.setIsActive(false); users.saveAndFlush(teacher);
        perform(get(PATH).with(as(student))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(PATH + "/" + id).with(as(student))).andExpect(status().isForbidden());
        teacher.setIsActive(true); users.saveAndFlush(teacher);
        subject.setTeacherId(other.getId()); subjects.saveAndFlush(subject);
        perform(get(PATH).with(as(student))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(PATH).with(as(teacher))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(PATH).with(as(other))).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        perform(get(PATH + "/" + id).with(as(teacher))).andExpect(status().isForbidden());
    }

    private Long create(User teacher, ClassEntity cls, Subject subject) throws Exception {
        String response = perform(post(PATH).with(as(teacher)).contentType(MediaType.APPLICATION_JSON).content(payload(cls, subject, future())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).get("id").asLong();
    }
    private String payload(ClassEntity cls, Subject subject, String due) throws Exception {
        return json.writeValueAsString(Map.of("classId", cls.getId(), "subjectId", subject.getId(), "title", "Homework",
                "instructions", "Explain the concept.", "maxMarks", 20, "dueAt", due));
    }
    private String future() { return Instant.now().plus(1, ChronoUnit.DAYS).toString(); }
    private User makeUser(String role) {
        return users.saveAndFlush(User.builder().email("assignment-" + UUID.randomUUID() + "@example.test")
                .fullName("Homework " + role).role(role).isActive(true).build());
    }
    private ClassEntity makeClass() { return classes.saveAndFlush(ClassEntity.builder().name("Homework class").build()); }
    private Subject makeSubject(ClassEntity cls, User teacher) {
        return subjects.saveAndFlush(Subject.builder().name("Homework subject").classId(cls.getId()).teacherId(teacher.getId()).build());
    }
    private void enroll(User student, ClassEntity cls) {
        enrollments.saveAndFlush(Enrollment.builder().studentId(student.getId()).classId(cls.getId()).build());
    }
    private RequestPostProcessor as(User user) { return user(user.getEmail()).roles(user.getRole().toUpperCase(java.util.Locale.ROOT)); }
    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception { return mvc.perform(request.with(clientAddress)); }
}
