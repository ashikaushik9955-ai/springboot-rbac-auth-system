package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String TEST_SECRET =
            "this-is-a-test-secret-key-at-least-32-bytes-long";

    private JwtUtil jwtUtil;
    private SecretKey secretKey;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecretString", TEST_SECRET);
        secretKey = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void accessTokenShouldContainUniqueJtiAndAccessType() {
        String firstToken = jwtUtil.generateAccessToken("user@example.com", List.of("ROLE_STUDENT"));
        String secondToken = jwtUtil.generateAccessToken("user@example.com", List.of("ROLE_STUDENT"));

        Claims firstClaims = parseClaims(firstToken);
        Claims secondClaims = parseClaims(secondToken);

        assertNotNull(firstClaims.getId());
        assertFalse(firstClaims.getId().isBlank());
        assertNotEquals(firstClaims.getId(), secondClaims.getId());
        assertEquals("ACCESS", firstClaims.get("type", String.class));
        assertEquals("user@example.com", firstClaims.getSubject());
    }

    @Test
    void refreshTokenShouldContainUniqueJtiAndRefreshType() {
        String firstToken = jwtUtil.generateRefreshToken("user@example.com");
        String secondToken = jwtUtil.generateRefreshToken("user@example.com");

        Claims firstClaims = parseClaims(firstToken);
        Claims secondClaims = parseClaims(secondToken);

        assertNotNull(firstClaims.getId());
        assertFalse(firstClaims.getId().isBlank());
        assertNotEquals(firstClaims.getId(), secondClaims.getId());
        assertEquals("REFRESH", firstClaims.get("type", String.class));
        assertEquals("user@example.com", firstClaims.getSubject());
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}