package com.learnova.config;

import org.junit.jupiter.api.Test;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.Date;
import static org.junit.jupiter.api.Assertions.assertEquals;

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
        assertEquals("student@example.test", jwtUtil.getEmailFromToken(token));
        assertEquals("student", jwtUtil.getRoleFromToken(token));
        assertEquals(1L, jwtUtil.getUserIdFromToken(token));
    }

    @Test
    void rejectsTamperedAndWrongKeyTokens() {
        JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 60_000);
        String token = jwtUtil.generateToken("student@example.test", "student", 1L);
        String[] parts = token.split("\\.");
        parts[2] = (parts[2].charAt(0) == 'A' ? "B" : "A") + parts[2].substring(1);
        assertFalse(jwtUtil.validateToken(String.join(".", parts)));
        assertFalse(new JwtUtil("other-valid-secret-with-more-than-thirty-two-bytes", 60_000).validateToken(token));
    }

    @Test
    void rejectsSignedTokenWithoutExpiryAndOversizedInput() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(VALID_SECRET, 60_000);
        SignedJWT token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256),
                new JWTClaimsSet.Builder().subject("student@example.test").issueTime(new Date()).build());
        token.sign(new MACSigner(VALID_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        assertFalse(jwtUtil.validateToken(token.serialize()));
        assertFalse(jwtUtil.validateToken("a".repeat(8193)));
    }
}
