package com.learnova.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String VALID_SECRET = "test-signing-key-with-more-than-thirty-two-bytes";

    @Test
    void rejectsSigningSecretsShorterThanHs256MinimumAtConstruction() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("short-secret", 60_000));
    }

    @Test
    void rejectsNonPositiveTokenExpirationAtConstruction() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil(VALID_SECRET, 0));
    }

    @Test
    void generatedTokensExpireAfterConfiguredLifetime() throws InterruptedException {
        JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 1);
        String token = jwtUtil.generateToken("student@example.test", "student", 1L);

        Thread.sleep(10);

        assertFalse(jwtUtil.validateToken(token));
    }

    @Test
    void acceptsValidUnexpiredTokens() {
        JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 60_000);
        String token = jwtUtil.generateToken("student@example.test", "student", 1L);

        assertTrue(jwtUtil.validateToken(token));
    }
}
