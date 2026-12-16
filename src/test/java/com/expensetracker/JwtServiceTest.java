package com.expensetracker;

import com.expensetracker.dao.entity.User;
import com.expensetracker.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "test-secret-key-at-least-32-characters-long!!";

    private final User user = User.builder().id(7L).email("samir@example.com").build();

    @Test
    void generatedToken_containsEmailAndUserId() {
        JwtService service = new JwtService(SECRET, 60_000);

        Claims claims = service.parse(service.generateAccessToken(user));

        assertEquals("samir@example.com", claims.getSubject());
        assertEquals(7L, ((Number) claims.get("userId")).longValue());
    }

    @Test
    void expiredToken_isRejected() {
        JwtService service = new JwtService(SECRET, -1_000);
        String token = service.generateAccessToken(user);

        assertThrows(JwtException.class, () -> service.parse(token));
    }

    @Test
    void tokenSignedWithAnotherKey_isRejected() {
        JwtService service = new JwtService(SECRET, 60_000);
        JwtService attacker = new JwtService("another-secret-key-at-least-32-characters-long!!", 60_000);

        String forged = attacker.generateAccessToken(user);

        assertThrows(JwtException.class, () -> service.parse(forged));
    }

    @Test
    void accessExpiration_isReturnedInSeconds() {
        assertEquals(900, new JwtService(SECRET, 900_000).getAccessExpirationSeconds());
    }
}