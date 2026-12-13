package com.Drynksinc.interactions_service.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /** Empty if there is no token, or it is invalid or expired. */
    public Optional<AuthUser> parse(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Optional.empty();
        }
        try {
            Claims c = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();

            Number id = c.get("userId", Number.class);
            if (id == null) {
                return Optional.empty();
            }

            return Optional.of(new AuthUser(
                    id.longValue(),
                    c.getSubject(),
                    Boolean.TRUE.equals(c.get("isAdult", Boolean.class))
            ));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty(); // token inválido = visitante
        }
    }
}