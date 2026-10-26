package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
        Map<String, String> body = Map.of(
                "email", "test.user." + System.currentTimeMillis() + "@skillnex.com",
                "password", "Password123!",
                "fullName", "Test Student",
                "role", "student"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.fullName").value("Test Student"))
                .andExpect(jsonPath("$.role").value("student"));
    }

    @Test
    public void testPublicRegistrationCannotAssignPrivilegedRole() throws Exception {
        Map<String, String> body = Map.of(
                "email", "privileged.user." + System.currentTimeMillis() + "@skillnex.com",
                "password", "Password123!",
                "fullName", "Unexpected Admin",
                "role", "admin"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    public void testLoginSuccess() throws Exception {
        Map<String, String> loginBody = Map.of(
                "email", "student@skillnex.com",
                "password", "Parth123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.email").value("student@skillnex.com"));
    }

    @Test
    public void testLoginInvalidCredentials() throws Exception {
        Map<String, String> loginBody = Map.of(
                "email", "student@skillnex.com",
                "password", "WrongPassword!"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginBody)))
                .andExpect(status().isUnauthorized());
    }
}
