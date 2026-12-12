package com.agrinexus;

import com.agrinexus.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTests {

    private static final String VALID_SECRET = "ValidSecretKeyWithAtLeastThirtyTwoChars!";

    @Test
    void failsFastWhenSecretIsMissingOrTooShort() {
        JwtService missingSecretService = new JwtService();
        assertThrows(IllegalStateException.class, () ->
                ReflectionTestUtils.invokeMethod(missingSecretService, "init"));

        JwtService blankSecretService = new JwtService();
        ReflectionTestUtils.setField(blankSecretService, "secret", "                                ");
        assertThrows(IllegalStateException.class, () ->
                ReflectionTestUtils.invokeMethod(blankSecretService, "init"));

        JwtService shortSecretService = new JwtService();
        ReflectionTestUtils.setField(shortSecretService, "secret", "too-short-secret-key-31-chars!!");
        assertThrows(IllegalStateException.class, () ->
                ReflectionTestUtils.invokeMethod(shortSecretService, "init"));
    }

    @Test
    void generatesAndValidatesTokenWithValidSecret() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", VALID_SECRET);
        ReflectionTestUtils.invokeMethod(jwtService, "init");

        String token = jwtService.generateToken("farmer@test.com", "FARMER");
        assertTrue(jwtService.isTokenValid(token));
        assertEquals("farmer@test.com", jwtService.extractEmail(token));
        assertEquals("FARMER", jwtService.extractRole(token));
    }

    @Test
    void rejectsTamperedAndExpiredTokens() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", VALID_SECRET);
        ReflectionTestUtils.invokeMethod(jwtService, "init");

        String validToken = jwtService.generateToken("farmer@test.com", "FARMER");
        String tamperedToken = validToken.substring(0, validToken.length() - 2) + "xx";
        assertFalse(jwtService.isTokenValid(tamperedToken));
        assertFalse(jwtService.isTokenValid("not.a.jwt"));

        String expiredToken = Jwts.builder()
                .subject("farmer@test.com")
                .claim("role", "FARMER")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(VALID_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
        assertFalse(jwtService.isTokenValid(expiredToken));
    }
}
