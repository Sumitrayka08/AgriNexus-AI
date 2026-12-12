package com.agrinexus;

import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTests {

    @Test
    void failsFastWhenSecretIsMissingOrTooShort() {
        JwtService missingSecretService = new JwtService();
        assertThrows(IllegalStateException.class, () ->
                ReflectionTestUtils.invokeMethod(missingSecretService, "init"));

        JwtService shortSecretService = new JwtService();
        ReflectionTestUtils.setField(shortSecretService, "secret", "too-short-secret-key-31-chars!!");
        assertThrows(IllegalStateException.class, () ->
                ReflectionTestUtils.invokeMethod(shortSecretService, "init"));
    }

    @Test
    void generatesAndValidatesTokenWithValidSecret() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", "ValidSecretKeyWithAtLeastThirtyTwoChars!");
        ReflectionTestUtils.invokeMethod(jwtService, "init");

        String token = jwtService.generateToken("farmer@test.com", "FARMER");
        assertTrue(jwtService.isTokenValid(token));
        assertEquals("farmer@test.com", jwtService.extractEmail(token));
        assertEquals("FARMER", jwtService.extractRole(token));
    }
}
