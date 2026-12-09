package com.ecommerce.common.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-unit-test-secret";

    @Test
    void roundTripPreservesClaims() {
        JwtService jwt = new JwtService(SECRET, 5);
        UUID userId = UUID.randomUUID();

        String token = jwt.generate(userId, "a@b.com", List.of("CUSTOMER", "ADMIN"));
        var claims = jwt.parse(token);

        assertEquals(userId.toString(), claims.getSubject());
        assertEquals("a@b.com", claims.get("email", String.class));
        assertEquals(List.of("CUSTOMER", "ADMIN"), claims.get("roles", List.class));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String token = new JwtService(SECRET, 5).generate(UUID.randomUUID(), "a@b.com", List.of("CUSTOMER"));
        JwtService other = new JwtService("another-secret-another-secret-another-secret-123", 5);

        assertThrows(JwtException.class, () -> other.parse(token));
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = new JwtService(SECRET, -1);
        String token = jwt.generate(UUID.randomUUID(), "a@b.com", List.of("CUSTOMER"));

        assertThrows(JwtException.class, () -> jwt.parse(token));
    }
}
