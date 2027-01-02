package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testRegisterNewUser() throws Exception {
        Map<String, Object> body = Map.of(
                "email", "test.user." + System.currentTimeMillis() + "@skillnex.com",
                "password", "Password123!",
                "fullName", "Test Student",
                "role", "student",
                "ageConfirmed", true
        );

        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.fullName").value("Test Student"))
                .andExpect(jsonPath("$.role").value("student"));
    }

    @Test
    public void rejectsUncheckedOrMissingAdultAgeConfirmation() throws Exception {
        Map<String, Object> body = new java.util.HashMap<>(Map.of(
                "email", "adult-check@example.test", "password", "Password123!",
                "fullName", "Test Student", "role", "student"));
        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ageConfirmed").exists());
        body.put("ageConfirmed", false);
        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ageConfirmed").exists());
    }

    @Test
    public void testPublicRegistrationCannotAssignPrivilegedRole() throws Exception {
        Map<String, Object> body = Map.of(
                "email", "privileged.user." + System.currentTimeMillis() + "@skillnex.com",
                "password", "Password123!",
                "fullName", "Unexpected Admin",
                "role", "admin",
                "ageConfirmed", true
        );

        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    public void testLoginSuccess() throws Exception {
        String email = "auth-fixture-" + java.util.UUID.randomUUID() + "@example.test";
        String password = java.util.UUID.randomUUID().toString();
        Map<String, Object> registration = Map.of("email", email, "password", password,
                "fullName", "Login fixture", "role", "student", "ageConfirmed", true);
        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated());

        perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    public void testLoginInvalidCredentials() throws Exception {
        Map<String, String> loginBody = Map.of(
                "email", "student@skillnex.com",
                "password", "WrongPassword!"
        );

        perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    public void testInvalidRegistrationReturnsConsistentValidationError() throws Exception {
        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    public void testUnauthenticatedRequestReturnsConsistentJsonError() throws Exception {
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/exams"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"))
                .andExpect(jsonPath("$.path").value("/api/exams"));
    }

    @Test
    public void testBackendRootReturnsJsonNotFoundAndHealthIsIndependent() throws Exception {
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Resource not found"));

        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser
    public void testMissingResourceReturnsConsistentNotFoundError() throws Exception {
        perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/exams/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Resource not found"));
    }

    @Test
    public void testDuplicateRegistrationReturnsConflict() throws Exception {
        String email = "duplicate." + System.currentTimeMillis() + "@skillnex.com";
        Map<String, Object> body = Map.of(
                "email", email,
                "password", "Password123!",
                "fullName", "Duplicate Test",
                "role", "student",
                "ageConfirmed", true
        );
        String content = objectMapper.writeValueAsString(body);

        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(content))
                .andExpect(status().isCreated());
        perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(content))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("The request conflicts with existing data"));
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }

}
