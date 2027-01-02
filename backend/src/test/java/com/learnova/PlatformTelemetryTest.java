package com.learnova;

import com.learnova.service.PlatformTelemetryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PlatformTelemetryTest {
    @Autowired MockMvc mvc;
    @Autowired PlatformTelemetryService telemetry;

    @Test @WithMockUser(roles="STUDENT")
    void rejectsStudent() throws Exception {
        perform(get("/api/admin/telemetry")).andExpect(status().isForbidden());
        perform(get("/api/admin/health")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles="TEACHER")
    void rejectsTeacher() throws Exception {
        perform(get("/api/admin/telemetry")).andExpect(status().isForbidden());
        perform(get("/api/admin/health")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles="ADMIN")
    void adminObtainsRecordedActivityAndRealDatabaseHealth() throws Exception {
        telemetry.record("AI notes","POST","student",200,120);
        perform(get("/api/admin/telemetry")).andExpect(status().isOk())
                .andExpect(jsonPath("$.aiRequests", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.trend.length()").value(7))
                .andExpect(jsonPath("$.counts.users").isNumber())
                .andExpect(jsonPath("$.counts.classes").isNumber())
                .andExpect(jsonPath("$.counts.enrolledLearners").isNumber())
                .andExpect(jsonPath("$.aiSuccessfulResponses", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.aiErrorResponses").isNumber())
                .andExpect(jsonPath("$.recentEvents[0].category").value("AI notes"))
                .andExpect(jsonPath("$.recentEvents[0].durationMs").value(120))
                .andExpect(jsonPath("$.health.database").value(true))
                .andExpect(jsonPath("$.health.apiKey").doesNotExist());
        perform(get("/api/admin/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.database").value(true));
        perform(post("/api/auth/login").contentType("application/json").content("{\"email\":\"private@example.test\",\"password\":\"DO_NOT_STORE\"}"));
        perform(get("/api/admin/telemetry"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("private@example.test"))))
                .andExpect(content().string(not(containsString("DO_NOT_STORE"))))
                .andExpect(jsonPath("$.recentEvents[0].category").value("Login"));
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }
}
