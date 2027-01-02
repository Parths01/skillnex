package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.model.*;
import com.learnova.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.List;
import java.util.UUID;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeacherAssessmentLifecycleTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired SubjectRepository subjects;
    @Autowired ClassRepository classes;
    @Autowired EnrollmentRepository enrollments;
    @Autowired TopicRepository topics;

    @Test
    void privateDraftCanBeReviewedPublishedAndGradedButNotChangedAfterPublication() throws Exception {
        User owner = actor("teacher"), other = actor("teacher"), enrolled = actor("student"), outsider = actor("student");
        var group = classes.saveAndFlush(ClassEntity.builder().name("Lifecycle fixture").build());
        var subject = subjects.saveAndFlush(Subject.builder().name("Lifecycle Science").teacherId(owner.getId()).classId(group.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().studentId(enrolled.getId()).classId(group.getId()).build());
        Map<String, Object> question = Map.of("questionText", "Which option is correct?", "optionA", "First", "optionB", "Second", "correctOption", "A", "marks", 3);
        Map<String, Object> draftBody = Map.of("title", "Reviewed private exam", "subjectId", subject.getId(),
                "durationMinutes", 20, "questions", List.of(question), "publish", false);
        long examId = id(perform(post("/api/exams"), owner, draftBody)
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("draft")));
        String exam = "/api/exams/" + examId;
        perform(get("/api/exams"), enrolled, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) examId))));
        perform(get(exam + "/questions"), enrolled, null).andExpect(status().isNotFound());
        perform(post(exam + "/start"), enrolled, Map.of()).andExpect(status().isConflict());
        perform(get(exam + "/questions"), other, null).andExpect(status().isForbidden());
        var page = json.readValue(perform(get(exam + "/questions"), owner, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].correctOption").value("A"))
                .andReturn().getResponse().getContentAsString(), Map.class);
        long questionId = ((Number) ((Map<?, ?>) ((List<?>) page.get("content")).getFirst()).get("id")).longValue();
        String questionPath = "/api/questions/" + questionId;
        perform(get(questionPath), other, null).andExpect(status().isForbidden());
        perform(post(exam + "/publish"), owner, Map.of()).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("active")).andExpect(jsonPath("$.totalMarks").value(3));
        perform(get("/api/exams"), outsider, null).andExpect(status().isOk()).andExpect(jsonPath("$.content[*].id", not(hasItem((int) examId))));
        perform(post(exam + "/start"), outsider, Map.of()).andExpect(status().isForbidden());
        perform(get(exam + "/questions"), enrolled, null).andExpect(status().isForbidden());
        long attemptId = id(perform(post(exam + "/start"), enrolled, Map.of()).andExpect(status().isCreated()));
        perform(get(exam + "/questions"), enrolled, null).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].correctOption").doesNotExist());
        perform(put(questionPath), owner, question).andExpect(status().isConflict());
        perform(delete(questionPath), owner, null).andExpect(status().isConflict());
        perform(put(exam), owner, draftBody).andExpect(status().isConflict());
        perform(post(exam + "/close"), owner, Map.of()).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("completed"));
        perform(post(exam + "/start"), enrolled, Map.of()).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(attemptId));
        perform(post("/api/exams/attempts/" + attemptId + "/submit"), enrolled,
                Map.of("answers", Map.of(String.valueOf(questionId), "A"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(3)).andExpect(jsonPath("$.reviewItems[0].correctAnswer").value("A"));
        perform(get("/api/exams/teacher/" + owner.getId() + "/results"), owner, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].percentage").value(100.0));
    }

    @Test
    void practiceQuizDraftIsHiddenAndPublishedQuizIsImmutableWithNoPrematureAnswerKey() throws Exception {
        User owner = actor("teacher"), learner = actor("student"), other = actor("teacher");
        var subject = subjects.saveAndFlush(Subject.builder().teacherId(owner.getId()).name("Quiz standalone").build());
        var topic = topics.saveAndFlush(Topic.builder().subjectId(subject.getId()).title("Practice topic").build());
        Map<String, Object> question = Map.of("questionText", "Choose the first answer", "optionA", "One", "optionB", "Two", "correctOption", "A", "marks", 2);
        long id = id(perform(post("/api/quizzes"), owner, Map.of("title", "Private practice", "topicId", topic.getId(),
                "questions", List.of(question), "isActive", false)).andExpect(status().isCreated()).andExpect(jsonPath("$.isActive").value(false)));
        var path = "/api/quizzes/" + id;
        perform(get("/api/quizzes/topic/" + topic.getId()), learner, null).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        perform(post(path + "/submit"), learner, Map.of("answers", Map.of())).andExpect(status().isNotFound());
        perform(get(path + "/questions"), other, null).andExpect(status().isForbidden());
        var stored = json.readValue(perform(get(path + "/questions"), owner, null).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].correctOption").value("A")).andReturn().getResponse().getContentAsString(), List.class);
        long qid = ((Number) ((Map<?, ?>) stored.getFirst()).get("id")).longValue();
        perform(post(path + "/publish"), owner, Map.of()).andExpect(status().isOk()).andExpect(jsonPath("$.totalMarks").value(2));
        perform(get(path + "/questions"), learner, null).andExpect(status().isOk()).andExpect(jsonPath("$[0].correctOption").doesNotExist());
        perform(put("/api/questions/" + qid), owner, question).andExpect(status().isConflict());
        perform(post(path + "/submit"), learner, Map.of("answers", Map.of(String.valueOf(qid), "A"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentMode").value("practice")).andExpect(jsonPath("$.score").value(2));
    }

    @Test
    void cannotPublishEmptyDraftOrAttachAnEmptyCorrectChoice() throws Exception {
        var teacher = actor("teacher");
        long id = id(perform(post("/api/exams"), teacher, Map.of("title", "Empty draft")).andExpect(status().isCreated()));
        perform(post("/api/exams/" + id + "/publish"), teacher, Map.of()).andExpect(status().isBadRequest());
        perform(post("/api/questions"), teacher, Map.of("examId", id, "questionText", "Malformed",
                "optionA", "A", "optionB", "B", "correctOption", "D", "optionD", "")).andExpect(status().isBadRequest());
    }

    private User actor(String role) {
        return users.saveAndFlush(User.builder().email("assessment-" + UUID.randomUUID() + "@example.test")
                .fullName("Assessment fixture").role(role).isActive(true).build());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, User actor, Object body) throws Exception {
        request.with(IsolatedMockClient.address()).with(user(actor.getEmail()).roles(actor.getRole().toUpperCase(java.util.Locale.ROOT)));
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }

    private long id(ResultActions result) throws Exception {
        return ((Number) json.readValue(result.andReturn().getResponse().getContentAsString(), Map.class).get("id")).longValue();
    }
}
