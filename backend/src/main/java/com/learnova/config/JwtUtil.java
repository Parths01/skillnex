package com.learnova.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;

@Component
public class JwtUtil {
    private static final int MAX_TOKEN_LENGTH = 8192;
    private final byte[] jwtSecret;
    private final long jwtExpirationMs;

    public JwtUtil(
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${jwt.expiration.ms:86400000}") long jwtExpirationMs) {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("jwt.secret must be at least 32 bytes for HS256");
        }
        if (jwtExpirationMs <= 0) {
            throw new IllegalStateException("jwt.expiration.ms must be greater than zero");
        }
        this.jwtSecret = jwtSecret.getBytes(StandardCharsets.UTF_8);
        this.jwtExpirationMs = jwtExpirationMs;
    }

    public String generateToken(String email, String role, Long userId) {
        long now = System.currentTimeMillis();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(email)
                .claim("role", role)
                .claim("userId", userId)
                .issueTime(new Date(now))
                .expirationTime(new Date(Math.addExact(now, jwtExpirationMs)))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(new MACSigner(jwtSecret));
            return jwt.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Unable to sign session token", exception);
        }
    }

    public String getEmailFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    public String getRoleFromToken(String token) {
        try {
            return parseClaims(token).getStringClaim("role");
        } catch (ParseException exception) {
            throw new IllegalArgumentException("Invalid JWT role", exception);
        }
    }

    public Long getUserIdFromToken(String token) {
        try {
            return parseClaims(token).getLongClaim("userId");
        } catch (ParseException exception) {
            throw new IllegalArgumentException("Invalid JWT user ID", exception);
        }
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private JWTClaimsSet parseClaims(String token) {
        if (token == null || token.isBlank() || token.length() > MAX_TOKEN_LENGTH) {
            throw new IllegalArgumentException("Invalid JWT");
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            JWSHeader header = jwt.getHeader();
            if (!JWSAlgorithm.HS256.equals(header.getAlgorithm())
                    || (header.getCriticalParams() != null && !header.getCriticalParams().isEmpty())
                    || !jwt.verify(new MACVerifier(jwtSecret))) {
                throw new IllegalArgumentException("Invalid JWT signature");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date now = new Date();
            Date expiration = claims.getExpirationTime();
            if (expiration == null || !expiration.after(now)
                    || (claims.getNotBeforeTime() != null && claims.getNotBeforeTime().after(now))
                    || claims.getSubject() == null || claims.getSubject().isBlank()) {
                throw new IllegalArgumentException("Invalid JWT claims");
            }
            return claims;
        } catch (ParseException | JOSEException exception) {
            throw new IllegalArgumentException("Invalid JWT", exception);
        }
    }
}
