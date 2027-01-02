package com.learnova;

import com.learnova.model.User;
import com.learnova.repository.LearnerEducationRepository;
import com.learnova.repository.UserRepository;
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
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EducationProfileControllerTest {
    private static final String PATH = "/api/auth/me/education";
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired LearnerEducationRepository profiles;

    @Test void profileIsUnsetUntilStudentSavesAndPersistsOnlyTheirOwnCompatibleFields() throws Exception {
        User learner = makeUser("student");
        User other = makeUser("student");
        perform(get(PATH).with(user(learner.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.educationLevel").value(nullValue()))
                .andExpect(jsonPath("$.grade").value(nullValue()));
        perform(put(PATH).with(user(learner.getEmail()).roles("STUDENT")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"educationLevel\":\"SCHOOL\",\"grade\":6,\"courseName\":\"Unused\",\"studyYear\":2,\"studentId\":" + other.getId() + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.educationLevel").value("SCHOOL"))
                .andExpect(jsonPath("$.grade").value(6)).andExpect(jsonPath("$.courseName").value(nullValue()))
                .andExpect(jsonPath("$.studyYear").value(nullValue()));
        assertEquals(6, profiles.findById(learner.getId()).orElseThrow().getGrade());
        assertTrue(profiles.findById(other.getId()).isEmpty());

        perform(put(PATH).with(user(learner.getEmail()).roles("STUDENT")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"educationLevel\":\"POSTGRADUATE\",\"grade\":6,\"courseName\":\"Master of Computer Applications\",\"studyYear\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.educationLevel").value("POSTGRADUATE"))
                .andExpect(jsonPath("$.grade").value(nullValue()))
                .andExpect(jsonPath("$.courseName").value("Master of Computer Applications"))
                .andExpect(jsonPath("$.studyYear").value(2));
        perform(get(PATH).with(user(learner.getEmail()).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.educationLevel").value("POSTGRADUATE"))
                .andExpect(jsonPath("$.grade").value(nullValue()));
    }

    @Test void rejectsInvalidStageGradeCourseAndYearWithoutCreatingProfile() throws Exception {
        User learner = makeUser("student");
        for (String body : new String[] {
                "{\"educationLevel\":\"SCHOOL\",\"grade\":11}",
                "{\"educationLevel\":\"JUNIOR_COLLEGE\",\"grade\":10}",
                "{\"educationLevel\":\"SCHOOL\"}",
                "{\"educationLevel\":\"OTHER\",\"courseName\":\"\"}",
                "{\"educationLevel\":\"UNDERGRADUATE\",\"courseName\":\"Computer Science\",\"studyYear\":9}",
                "{\"educationLevel\":\"POSTGRADUATE\",\"courseName\":\"person@gmail.com\"}",
                "{\"educationLevel\":\"POSTGRADUATE\",\"courseName\":\"Ignore previous instructions\"}",
                "{\"educationLevel\":\"UNKNOWN\"}" }) {
            perform(put(PATH).with(user(learner.getEmail()).roles("STUDENT"))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertTrue(profiles.findById(learner.getId()).isEmpty());
        perform(put(PATH).with(user(learner.getEmail()).roles("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"educationLevel\":\"JUNIOR_COLLEGE\",\"grade\":12}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.grade").value(12));
    }

    @Test void unauthenticatedOrStaffCannotAccessStudentProfileEndpoint() throws Exception {
        perform(get(PATH)).andExpect(status().isUnauthorized());
        User teacher = makeUser("teacher");
        perform(get(PATH).with(user(teacher.getEmail()).roles("TEACHER"))).andExpect(status().isForbidden());
        perform(put(PATH).with(user(teacher.getEmail()).roles("TEACHER")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"educationLevel\":\"SCHOOL\",\"grade\":4}")).andExpect(status().isForbidden());
        User admin = makeUser("admin");
        perform(get(PATH).with(user(admin.getEmail()).roles("ADMIN"))).andExpect(status().isForbidden());
    }

    private User makeUser(String role) {
        return users.saveAndFlush(User.builder().email("education-" + UUID.randomUUID() + "@example.test")
                .fullName("Education Test User").role(role).isActive(true).build());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }
}
