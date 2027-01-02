package com.learnova;

import com.learnova.model.*;
import com.learnova.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MaterialPublicationControllerTest {
    static final String TEACHER = "teacher@skillnex.com";
    static final String OTHER_TEACHER = "amit.teacher@skillnex.com";
    static final String STUDENT = "student@skillnex.com";
    static final String OUTSIDE = "student1@gmail.com";
    static final String API = "/api/material-publications";
    @Autowired MockMvc mvc;
    @Autowired SubjectRepository subjects;
    @Autowired SubjectMaterialRepository materials;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired EnrollmentRepository enrollments;
    @Autowired MaterialPublicationRepository publications;
    private final ObjectMapper json = new ObjectMapper();
    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    record Fixture(Long material, Long subject, Long enrollment) {}
    Fixture setup() {
        Long teacherId = users.findByEmail(TEACHER).orElseThrow().getId();
        Long learnerId = users.findByEmail(STUDENT).orElseThrow().getId();
        ClassEntity cls = classes.saveAndFlush(ClassEntity.builder().name("Synthetic publication class").build());
        Subject subject = subjects.saveAndFlush(Subject.builder().name("Synthetic study subject").classId(cls.getId())
                .teacherId(teacherId).build());
        Enrollment enrolled = enrollments.saveAndFlush(Enrollment.builder().classId(cls.getId()).studentId(learnerId).build());
        SubjectMaterial material = materials.saveAndFlush(new SubjectMaterial(subject.getId(), null, "Reviewed note",
                SubjectMaterial.TEXT_NOTE_FILENAME, "Synthetic academic content version one.", teacherId));
        return new Fixture(material.getId(), subject.getId(), enrolled.getId());
    }

    String review(Long id) throws Exception {
        String body = mvc.perform(get(API+"/teacher/{id}", id).with(clientAddress).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.materialId").value(id)).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("reviewDigest").asText();
    }
    String request(String digest, boolean confirmed) {
        return "{\"reviewDigest\":\"" + digest + "\",\"confirmed\":" + confirmed + "}";
    }

    @Test
    void publicationIsExplicitVersionedScopedAndWithdrawable() throws Exception {
        Fixture fixture = setup();
        Long id = fixture.material();
        mvc.perform(get(API+"/teacher").with(clientAddress).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.materialId == "+id+")]").exists());
        mvc.perform(get(API+"/student").with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.materialId == "+id+")]").isEmpty());
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isNotFound());
        mvc.perform(get(API+"/teacher/{id}",id).with(clientAddress).with(user(OTHER_TEACHER).roles("TEACHER")))
                .andExpect(status().isForbidden());
        mvc.perform(get(API+"/teacher/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isForbidden());
        String digest = review(id);
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,false)))
                .andExpect(status().isBadRequest());
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(OTHER_TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,true)))
                .andExpect(status().isForbidden());
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publishedMatchesDraft").value(true));
        publications.flush();
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publishedMatchesDraft").value(true));
        assertEquals(1L, publications.findAll().stream().filter(p -> p.getMaterialId().equals(id)).count());
        mvc.perform(get(API+"/student").with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[?(@.materialId == "+id+")]").exists())
                .andExpect(jsonPath("$.content[?(@.materialId == "+id+")].content").isEmpty())
                .andExpect(jsonPath("$.content[?(@.materialId == "+id+")].fileName").isEmpty());
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(OUTSIDE).roles("STUDENT")))
                .andExpect(status().isNotFound());
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("Synthetic academic content version one."))
                .andExpect(jsonPath("$.reviewDigest").doesNotExist()).andExpect(header().string("Cache-Control", "no-store"));

        SubjectMaterial privateSource = materials.findById(id).orElseThrow();
        privateSource.update("Private updated title", null, "Synthetic draft version two.");
        materials.saveAndFlush(privateSource);
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Reviewed note"))
                .andExpect(jsonPath("$.content").value("Synthetic academic content version one."));
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,true)))
                .andExpect(status().isConflict());
        String newer = review(id);
        mvc.perform(put(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(newer,true)))
                .andExpect(status().isOk());
        publications.flush();
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("Synthetic draft version two."));
        mvc.perform(delete(API+"/teacher/{id}",id).with(clientAddress).with(user(OTHER_TEACHER).roles("TEACHER"))).andExpect(status().isForbidden());
        mvc.perform(delete(API+"/teacher/{id}",id).with(clientAddress).with(user(TEACHER).roles("TEACHER"))).andExpect(status().isNoContent());
        publications.flush();
        mvc.perform(get(API+"/student/{id}",id).with(clientAddress).with(user(STUDENT).roles("STUDENT"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/subjects/{subject}/materials/{id}/content",fixture.subject(),id).with(clientAddress).with(user(TEACHER).roles("TEACHER")))
                .andExpect(status().isOk()).andExpect(content().string("Synthetic draft version two."));
    }

    @Test
    void assignmentAndEnrollmentAreRecheckedAndStandaloneMaterialCannotPublish() throws Exception {
        Fixture fixture = setup();
        String digest = review(fixture.material());
        mvc.perform(put(API+"/teacher/{id}",fixture.material()).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(digest,true))).andExpect(status().isOk());
        publications.flush();
        enrollments.deleteById(fixture.enrollment()); enrollments.flush();
        mvc.perform(get(API+"/student/{id}",fixture.material()).with(clientAddress).with(user(STUDENT).roles("STUDENT"))).andExpect(status().isNotFound());
        Long teacherId = users.findByEmail(TEACHER).orElseThrow().getId();
        Subject standalone = subjects.saveAndFlush(Subject.builder().name("Standalone").teacherId(teacherId).build());
        SubjectMaterial local = materials.saveAndFlush(new SubjectMaterial(standalone.getId(),null,"Private notes",
                SubjectMaterial.TEXT_NOTE_FILENAME,"Academic text",teacherId));
        mvc.perform(get(API+"/teacher/{id}",local.getId()).with(clientAddress).with(user(TEACHER).roles("TEACHER"))).andExpect(status().isForbidden());
        mvc.perform(get(API+"/student").with(clientAddress).with(user(TEACHER).roles("TEACHER"))).andExpect(status().isForbidden());
        mvc.perform(get(API+"/teacher/{id}",fixture.material()).with(clientAddress)).andExpect(status().isUnauthorized());

        Fixture withdrawnByDeletion = setup();
        String newDigest = review(withdrawnByDeletion.material());
        mvc.perform(put(API+"/teacher/{id}",withdrawnByDeletion.material()).with(clientAddress).with(user(TEACHER).roles("TEACHER"))
                .contentType(MediaType.APPLICATION_JSON).content(request(newDigest,true))).andExpect(status().isOk());
        publications.flush();
        materials.deleteById(withdrawnByDeletion.material()); materials.flush();
        mvc.perform(get(API+"/student/{id}",withdrawnByDeletion.material()).with(clientAddress).with(user(STUDENT).roles("STUDENT")))
                .andExpect(status().isNotFound());
    }
}
