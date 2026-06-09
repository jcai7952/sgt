package com.sgt.user.util;

import io.jsonwebtoken.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类 (兼容 JJWT 0.9.1)
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret:s3cr3tK3y!@#SGT2024}")
    private String secret;

    @Value("${jwt.expiration:86400000}") // 24小时
    private long expirationMs;

    public String generateToken(Long userId, String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("role", role);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(SignatureAlgorithm.HS256, secret.getBytes(StandardCharsets.UTF_8))
                .compact();
    }

    public String getUsername(String token) {
        return parseToken(token).getBody().getSubject();
    }

    public Long getUserId(String token) {
        Object userId = parseToken(token).getBody().get("userId");
        return userId != null ? ((Number) userId).longValue() : null;
    }

    public String getRole(String token) {
        return String.valueOf(parseToken(token).getBody().get("role"));
    }

    public boolean validate(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 验证 Token 有效（与 validate 相同，提供统一命名）
     */
    public boolean validateToken(String token) {
        return validate(token);
    }

    /**
     * 获取 Token 过期时间
     */
    public Date getExpiration(String token) {
        try {
            return parseToken(token).getBody().getExpiration();
        } catch (Exception e) {
            return new Date();
        }
    }

    private Jws<Claims> parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(secret.getBytes(StandardCharsets.UTF_8))
                .parseClaimsJws(token);
    }
}
