package com.insightagent.security;

import com.insightagent.config.InsightProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {
    private final InsightProperties properties;
    private final SecretKey key;

    public JwtService(InsightProperties properties) {
        this.properties = properties;
        String secret = properties.security().jwtSecret();
        if (secret == null || secret.length() < 32) {
            secret = "local-development-secret-that-is-long-enough-for-hmac-signing";
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(properties.security().jwtTtlMinutes() * 60);
        return Jwts.builder()
                .subject(principal.id().toString())
                .claim("username", principal.username())
                .claim("role", principal.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    public UserPrincipal parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build()
                .parseSignedClaims(token)
                .getPayload();
        return new UserPrincipal(
                UUID.fromString(claims.getSubject()),
                claims.get("username", String.class),
                Role.valueOf(claims.get("role", String.class))
        );
    }
}

