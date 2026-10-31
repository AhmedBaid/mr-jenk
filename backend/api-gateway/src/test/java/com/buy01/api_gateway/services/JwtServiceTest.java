package com.buy01.api_gateway.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {

    private static final String SECRET = "c3VwZXItc2VjdXJlLXRlc3Qta2V5LWZvci1qd3QtMTIzNDU2Nzg5MA==";

    private JwtService jwtService;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", SECRET);
        signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));
    }

    @Test
    void extractsTheUserIdAndRoleFromAValidToken() {
        String token = tokenExpiringAt(Instant.now().plusSeconds(300));

        assertEquals("user-123", jwtService.extractId(token));
        assertEquals("SELLER", jwtService.extractRole(token));
        assertFalse(jwtService.isTokenExpired(token));
    }

    @Test
    void rejectsAnExpiredToken() {
        String token = tokenExpiringAt(Instant.now().minusSeconds(60));

        assertThrows(ExpiredJwtException.class, () -> jwtService.isTokenExpired(token));
    }

    private String tokenExpiringAt(Instant expiry) {
        return Jwts.builder()
                .subject("user-123")
                .claim("role", "SELLER")
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }
}
