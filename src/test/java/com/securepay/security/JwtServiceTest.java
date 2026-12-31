package com.securepay.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret",
                "VGhpc0lzQVRlc3RPbmx5U2VjcmV0S2V5Rm9yU2VjdXJlUGF5IQ==");
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration",
                60_000L);
    }

    @Test
    void generateAccessTokenShouldContainEmailAndBeValid() {
        String token = jwtService.generateAccessToken("user@example.com");

        assertEquals("user@example.com", jwtService.extractEmail(token));
        assertTrue(jwtService.isTokenValid(token, "user@example.com"));
        assertFalse(jwtService.isTokenValid(token, "other@example.com"));
    }

    @Test
    void isTokenValidShouldRejectExpiredToken() {
        ReflectionTestUtils.setField(jwtService, "accessTokenExpiration", 0L);
        String token = jwtService.generateAccessToken("user@example.com");

        assertFalse(jwtService.isTokenValid(token, "user@example.com"));
    }

    @Test
    void isTokenValidShouldRejectMalformedToken() {
        assertFalse(jwtService.isTokenValid("not-a-jwt", "user@example.com"));
    }
}
