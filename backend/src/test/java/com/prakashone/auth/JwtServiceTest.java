package com.prakashone.auth;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = Base64.getEncoder().encodeToString(
        "prakash-one-test-secret-key-32-bytes-minimum".getBytes(StandardCharsets.UTF_8));

    @Test
    void generatedTokenContainsUserEmailAndIsValid() {
        JwtService service = new JwtService(SECRET, 60_000);
        AppUser user = new AppUser("Test Owner", "Test Business", "owner@example.com", "hash");

        String token = service.generateToken(user);

        assertEquals("owner@example.com", service.extractSubject(token));
        assertTrue(service.isValid(token, "OWNER@example.com"));
        assertFalse(service.isValid(token, "someone@example.com"));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService service = new JwtService(SECRET, -1);
        AppUser user = new AppUser("Test Owner", "Test Business", "owner@example.com", "hash");

        String token = service.generateToken(user);

        assertThrows(RuntimeException.class, () -> service.isValid(token, "owner@example.com"));
    }

    @Test
    void malformedTokenIsRejected() {
        JwtService service = new JwtService(SECRET, 60_000);

        assertThrows(RuntimeException.class, () -> service.extractSubject("not-a-jwt"));
    }
}
