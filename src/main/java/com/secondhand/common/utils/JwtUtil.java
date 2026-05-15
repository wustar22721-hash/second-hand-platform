package com.secondhand.common.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类 — 负责 Token 的生成、解析、校验
 */
@Slf4j
public class JwtUtil {

    /** 默认密钥（生产环境应从配置读取并覆盖） */
    private static final String DEFAULT_SECRET = "second-hand-platform-default-secret-key-2025-must-be-at-least-256-bits-long!!";
    /** Access Token 有效期：2小时（毫秒） */
    public static final long ACCESS_TOKEN_EXPIRE = 2 * 60 * 60 * 1000L;
    /** Refresh Token 有效期：7天（毫秒） */
    public static final long REFRESH_TOKEN_EXPIRE = 7 * 24 * 60 * 60 * 1000L;

    /**
     * 获取签名密钥
     */
    private static SecretKey getSecretKey(String secret) {
        String key = (secret != null && !secret.isBlank()) ? secret : DEFAULT_SECRET;
        return Keys.hmacShaKeyFor(key.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 Access Token
     */
    public static String generateAccessToken(String secret, Long userId, String username, String role) {
        return generateToken(secret, userId, username, role, ACCESS_TOKEN_EXPIRE, 0L);
    }

    public static String generateAccessToken(String secret, Long userId, String username, String role, long tokenVersion) {
        return generateToken(secret, userId, username, role, ACCESS_TOKEN_EXPIRE, tokenVersion);
    }

    /**
     * 生成 Refresh Token
     */
    public static String generateRefreshToken(String secret, Long userId, String username, String role) {
        return generateToken(secret, userId, username, role, REFRESH_TOKEN_EXPIRE, 0L);
    }

    public static String generateRefreshToken(String secret, Long userId, String username, String role, long tokenVersion) {
        return generateToken(secret, userId, username, role, REFRESH_TOKEN_EXPIRE, tokenVersion);
    }

    /**
     * 生成 Token
     */
    private static String generateToken(String secret, Long userId, String username, String role,
                                         long expireMillis, long tokenVersion) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);
        claims.put("tokenVersion", tokenVersion);

        Date now = new Date();
        Date expireTime = new Date(now.getTime() + expireMillis);

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(now)
                .expiration(expireTime)
                .signWith(getSecretKey(secret))
                .compact();
    }

    /**
     * 生成 Token（无版本号，兼容旧调用）
     */
    private static String generateToken(String secret, Long userId, String username, String role, long expireMillis) {
        return generateToken(secret, userId, username, role, expireMillis, 0L);
    }

    /**
     * 解析 Token 中的所有声明
     */
    public static Claims parseClaims(String secret, String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSecretKey(secret))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.warn("JWT 已过期: {}", e.getMessage());
            throw e;
        } catch (UnsupportedJwtException | MalformedJwtException | SignatureException | IllegalArgumentException e) {
            log.warn("JWT 解析失败: {}", e.getMessage());
            throw new RuntimeException("无效的 Token", e);
        }
    }

    /**
     * 从 Token 中提取用户 ID
     */
    public static Long getUserId(String secret, String token) {
        Claims claims = parseClaims(secret, token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从 Token 中提取用户名
     */
    public static String getUsername(String secret, String token) {
        return parseClaims(secret, token).getSubject();
    }

    /**
     * 校验 Token 是否有效（不抛出异常即有效）
     */
    public static boolean validateToken(String secret, String token) {
        try {
            parseClaims(secret, token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断 Token 是否在过期前 30 分钟内（用于自动刷新）
     */
    public static boolean isTokenExpiringSoon(String secret, String token) {
        try {
            Claims claims = parseClaims(secret, token);
            Date expiration = claims.getExpiration();
            long remaining = expiration.getTime() - System.currentTimeMillis();
            return remaining > 0 && remaining < 30 * 60 * 1000L;
        } catch (Exception e) {
            return false;
        }
    }
}
