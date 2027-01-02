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
import java.util.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TeacherPlannerAndBankTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired SubjectRepository subjects;
    @Autowired ClassRepository classes;
    @Autowired TopicRepository topics;

    @Test
    void plansArePrivateAndClassScopedAndSupportCrud() throws Exception {
        User teacher = actor("teacher"), other = actor("teacher"), learner = actor("student");
        var cls = classes.saveAndFlush(ClassEntity.builder().name("Planner fixture").build());
        var another = classes.saveAndFlush(ClassEntity.builder().name("Other fixture").build());
        var subject = subject(teacher, cls);
        var otherSubject = subject(other, cls); // both assigned to same class, still private plans
        subject(other, another);
        var topic = topics.saveAndFlush(Topic.builder().subjectId(subject.getId()).title("Planning concepts").build());
        var foreignTopic = topics.saveAndFlush(Topic.builder().subjectId(otherSubject.getId()).title("Other concepts").build());
        String path = "/api/teacher/plans";
        Map<String, Object> body = Map.of("classId", cls.getId(), "topicId", topic.getId(), "plannedDate", "2027-02-10", "title", "Teach sets", "notes", "Practice examples", "status", "planned");
        long id = id(perform(post(path), teacher, body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.teacherId").value(teacher.getId()))
                .andExpect(jsonPath("$.status").value("planned")));
        perform(get(path).param("classId", cls.getId().toString()), teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Teach sets"));
        perform(get(path).param("classId", cls.getId().toString()), other, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
        perform(get(path).param("classId", cls.getId().toString()), learner, null).andExpect(status().isForbidden());
        perform(get(path).param("classId", another.getId().toString()), teacher, null).andExpect(status().isForbidden());
        Map<String,Object> changed = new HashMap<>(body);
        changed.put("status", "completed");
        perform(put(path + "/" + id), teacher, changed).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("completed"));
        perform(put(path + "/" + id), other, changed).andExpect(status().isNotFound());
        changed.put("topicId", foreignTopic.getId());
        perform(post(path), teacher, changed).andExpect(status().isForbidden());
        changed.put("topicId", topic.getId()); changed.put("status", "made-up");
        perform(post(path), teacher, changed).andExpect(status().isBadRequest());
        perform(delete(path + "/" + id), other, null).andExpect(status().isNotFound());
        perform(delete(path + "/" + id), teacher, null).andExpect(status().isNoContent());
        perform(get(path).param("classId", cls.getId().toString()), teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void practiceBankFiltersActualTagsAndSearchWithoutLeakingOtherSubjectsOrExamKeys() throws Exception {
        User teacher = actor("teacher"), other = actor("teacher"), learner = actor("student");
        var cls = classes.saveAndFlush(ClassEntity.builder().name("Bank fixture").build());
        var subject = subject(teacher, cls);
        var otherSubject = subject(other, cls);
        var topic = topics.saveAndFlush(Topic.builder().subjectId(subject.getId()).title("Arithmetic").build());
        var foreignTopic = topics.saveAndFlush(Topic.builder().subjectId(otherSubject.getId()).title("Private topic").build());
        Map<String, Object> base = new HashMap<>(Map.of("subjectId", subject.getId(), "questionText", "Calculate 50% of six.", "optionA", "Three", "optionB", "Four", "correctOption", "A", "marks", 2));
        Map<String, Object> tagged = new HashMap<>(base);
        tagged.put("practiceTopicId", topic.getId()); tagged.put("practiceDifficulty", "easy");
        long qid = id(perform(post("/api/questions"), teacher, tagged).andExpect(status().isCreated())
                .andExpect(jsonPath("$.practiceDifficulty").value("easy"))
                .andExpect(jsonPath("$.practiceTopicId").value(topic.getId())));
        base.put("questionText", "A different example");
        long legacy = id(perform(post("/api/questions"), teacher, base).andExpect(status().isCreated()));
        Map<String, Object> wrongTopic = new HashMap<>(tagged);
        wrongTopic.put("practiceTopicId", foreignTopic.getId());
        perform(post("/api/questions"), teacher, wrongTopic).andExpect(status().isBadRequest());
        String bank = "/api/questions/bank/" + subject.getId();
        perform(get(bank).param("topicId", topic.getId().toString()).param("difficulty", "easy").param("search", "50%").param("marks", "2"), teacher, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(qid));
        perform(get(bank).param("topicId", "-1").param("difficulty", "unrated"), teacher, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(legacy));
        perform(get(bank).param("search", "%"), teacher, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(qid));
        perform(get(bank).param("difficulty", "fictional"), teacher, null).andExpect(status().isBadRequest());
        perform(get(bank).param("size", "101"), teacher, null).andExpect(status().isBadRequest());
        perform(get(bank), other, null).andExpect(status().isForbidden());
        perform(get(bank), learner, null).andExpect(status().isForbidden());
        tagged.put("practiceDifficulty", "hard");
        perform(put("/api/questions/" + qid), teacher, tagged).andExpect(status().isOk()).andExpect(jsonPath("$.practiceDifficulty").value("hard"));
        perform(get(bank).param("difficulty", "easy"), teacher, null).andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
        long exam = id(perform(post("/api/exams"), teacher, Map.of("title", "Private exam", "subjectId", subject.getId())).andExpect(status().isCreated()));
        Map<String,Object> examQuestion = new HashMap<>(base); examQuestion.put("examId", exam);
        perform(post("/api/questions"), teacher, examQuestion).andExpect(status().isCreated());
        examQuestion.put("practiceDifficulty","easy");
        perform(post("/api/questions"), teacher, examQuestion).andExpect(status().isBadRequest());
        perform(get(bank), teacher, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].examId", everyItem(nullValue())));
    }

    private Subject subject(User teacher, ClassEntity cls) {
        return subjects.saveAndFlush(Subject.builder().teacherId(teacher.getId()).classId(cls.getId()).name("Fixture subject").build());
    }

    private User actor(String role) {
        return users.saveAndFlush(User.builder().email("planner-" + UUID.randomUUID() + "@example.test")
                .fullName("Planner fixture").role(role).isActive(true).build());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, User actor, Object body) throws Exception {
        request.with(IsolatedMockClient.address()).with(user(actor.getEmail()).roles(actor.getRole().toUpperCase(Locale.ROOT)));
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }

    private long id(ResultActions result) throws Exception {
        return ((Number) json.readValue(result.andReturn().getResponse().getContentAsString(), Map.class).get("id")).longValue();
    }
}
