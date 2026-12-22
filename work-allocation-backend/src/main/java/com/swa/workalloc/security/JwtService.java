package com.swa.workalloc.security;

import com.swa.workalloc.account.LoginAccount;
import com.swa.workalloc.account.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtService {

    private final SecretKey key;
    private final Duration expiry;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiry-minutes}") long expiryMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiry = Duration.ofMinutes(expiryMinutes);
    }

    public String generate(LoginAccount account) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(String.valueOf(account.getId()))
                .claim("role", account.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)));
        if (account.getOrganizationId() != null) { // a super admin belongs to no organization
            builder.claim("orgId", account.getOrganizationId());
        }
        return builder.signWith(key).compact();
    }

    /** Throws JwtException if the token is invalid, tampered with or expired. */
    public CurrentUser parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new CurrentUser(
                Long.valueOf(claims.getSubject()),
                Role.valueOf(claims.get("role", String.class)),
                claims.get("orgId", Long.class));
    }
}
