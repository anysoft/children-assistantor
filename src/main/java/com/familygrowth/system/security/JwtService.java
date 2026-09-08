package com.familygrowth.system.security;

import com.familygrowth.common.exception.UnauthorizedException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Service
public class JwtService {
    private final AuthProperties properties;
    public JwtService(AuthProperties properties) { this.properties = properties; }

    public String createAccessToken(CurrentUser user) {
        Instant now = Instant.now();
        return Jwts.builder().subject(String.valueOf(user.id())).claim("username", user.username())
                .claim("roles", user.platformRoles()).issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTtl()))).signWith(key()).compact();
    }

    public long expiresInSeconds() { return properties.accessTtl().toSeconds(); }

    public long parseUserId(String token) {
        try { return Long.parseLong(Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload().getSubject()); }
        catch (Exception e) { throw new UnauthorizedException("Access Token 无效或已过期"); }
    }

    private SecretKey key() {
        String secret = properties.jwtSecret();
        if (!StringUtils.hasText(secret) || secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("JWT_SECRET 必须配置且至少 32 字节");
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
