package com.learnova;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class SubjectControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired TopicRepository topics;
    @Autowired EnrollmentRepository enrollments;

    private static final String TEACHER = "teacher@skillnex.com";
    private static final String OTHER = "amit.teacher@skillnex.com";
    private static final String STUDENT = "student@skillnex.com";

    private Subject general() {
        return subjects.saveAndFlush(Subject.builder().name("Synthetic standalone algebra")
                .teacherId(users.findByEmail(TEACHER).orElseThrow().getId()).build());
    }
    @Test
    public void catalogAndClassSubjectsRequireCorrectReadScope() throws Exception {
        var general = general();
        var cls = classes.saveAndFlush(ClassEntity.builder().name("Synthetic private class").build());
        var restricted = subjects.saveAndFlush(Subject.builder().name("Private algebra").classId(cls.getId())
                .teacherId(users.findByEmail(TEACHER).orElseThrow().getId()).build());
        perform(get("/api/subjects").with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == "+general.getId()+")]").exists())
                .andExpect(jsonPath("$[?(@.id == "+restricted.getId()+")]").isEmpty());
        perform(get("/api/subjects/{id}", restricted.getId()).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isForbidden());
        perform(get("/api/subjects/{id}/topics", restricted.getId()).with(user(OTHER).roles("TEACHER")))
                .andExpect(status().isForbidden());
        enrollments.saveAndFlush(Enrollment.builder().classId(cls.getId())
                .studentId(users.findByEmail(STUDENT).orElseThrow().getId()).build());
        perform(get("/api/subjects/{id}/topics", restricted.getId()).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        perform(post("/api/subjects").with(user(OTHER).roles("TEACHER")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Unauthorized assignment\",\"classId\":"+cls.getId()+"}"))
                .andExpect(status().isForbidden());
    }
    @Test
    public void teacherCanEditAndDeleteOnlyOwnedUnusedRecords() throws Exception {
        var subject = general();
        var topic = topics.saveAndFlush(Topic.builder().subjectId(subject.getId()).title("Synthetic topic").build());
        perform(put("/api/subjects/{id}",subject.getId()).with(user(OTHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Unauthorized\"}"))
                .andExpect(status().isForbidden());
        perform(put("/api/subjects/{id}",subject.getId()).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Edited subject\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Edited subject"));
        perform(delete("/api/subjects/{id}",subject.getId()).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isConflict());
        perform(put("/api/subjects/{id}/topics/{topicId}",subject.getId(),topic.getId()).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Revised topic\",\"orderIndex\":4}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.orderIndex").value(4));
        perform(delete("/api/subjects/{id}/topics/{topicId}",subject.getId(),topic.getId()).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isForbidden());
        perform(delete("/api/subjects/{id}/topics/{topicId}",subject.getId(),topic.getId()).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isNoContent());
        topics.flush();
        perform(delete("/api/subjects/{id}",subject.getId()).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isNoContent());
    }
    @Test
    public void noteAndPdfMaterialMetadataAndContentAreStaffPrivate() throws Exception {
        var subject = general();
        var otherSubject = general();
        var topic = topics.saveAndFlush(Topic.builder().subjectId(subject.getId()).title("Synthetic topic").build());
        perform(post("/api/subjects/{id}/materials/notes",subject.getId()).with(user(OTHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Note\",\"content\":\"Synthetic text\"}"))
                .andExpect(status().isForbidden());
        perform(post("/api/subjects/{id}/materials/notes", subject.getId()).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Note\",\"content\":\"Synthetic text\",\"topicId\":"+topic.getId()+"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.textNote").value(true));
        String response = perform(get("/api/subjects/{id}/materials",subject.getId()).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Note"))
                .andExpect(jsonPath("$[0].extractedText").doesNotExist()).andReturn().getResponse().getContentAsString();
        var materialId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get(0).get("id").asLong();
        perform(get("/api/subjects/{id}/materials",subject.getId()).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isForbidden());
        perform(get("/api/subjects/{id}/materials/{mid}/content",subject.getId(),materialId).with(user(OTHER).roles("TEACHER")))
                .andExpect(status().isForbidden());
        perform(get("/api/subjects/{id}/materials/{mid}/content",otherSubject.getId(),materialId).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isNotFound());
        perform(get("/api/subjects/{id}/materials/{mid}/content",subject.getId(),materialId).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(content().string("Synthetic text"));
        perform(put("/api/subjects/{id}/materials/{mid}",subject.getId(),materialId).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Changed note\",\"content\":\"Revised synthetic text\",\"topicId\":"+topic.getId()+"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Changed note"));
        perform(delete("/api/subjects/{id}/topics/{tid}",subject.getId(),topic.getId()).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isConflict());
        perform(delete("/api/subjects/{id}/materials/{mid}",subject.getId(),materialId).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isNoContent());
        mockMvc.perform(multipart("/api/subjects/{id}/materials",subject.getId()).with(IsolatedMockClient.address())
                .file(new MockMultipartFile("file","fake.pdf","application/pdf","Not a PDF".getBytes()))
                .param("title","Invalid PDF").with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testSubjectsRequireAuthentication() throws Exception {
        perform(get("/api/subjects")).andExpect(status().isUnauthorized());
    }
    private org.springframework.test.web.servlet.ResultActions perform(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(IsolatedMockClient.address()));
    }
}
