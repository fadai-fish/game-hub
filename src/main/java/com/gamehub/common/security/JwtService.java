/*
 * JWT 签发与校验 JwtService
 * 职责：用 JJWT 签发 HS256 Access Token（sub/username/jti/iat/exp），
 * 并解析校验签名与有效期，不自行实现底层密码学逻辑。
 */
package com.gamehub.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * JWT 签发与校验，底层签名/验签由 JJWT 完成，不自行实现密码学逻辑。
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final Duration accessTokenTtl;

    public JwtService(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtl = properties.accessTokenTtl();
    }

    public record IssuedToken(String token, Instant expiresAt) {
    }

    /**
     * 签发 Access Token：sub = 用户 ID，附带 username、jti、iat、exp。
     */
    public IssuedToken issue(Long userId, String username) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(accessTokenTtl);
        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return new IssuedToken(token, expiresAt);
    }

    /**
     * 解析并校验签名与有效期；过期抛 ExpiredJwtException，签名/格式错误抛 JwtException。
     */
    public AuthUser authenticate(String token) throws JwtException, IllegalArgumentException {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return new AuthUser(Long.valueOf(claims.getSubject()), claims.get("username", String.class));
    }
}
