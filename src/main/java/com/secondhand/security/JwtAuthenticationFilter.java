package com.secondhand.security;

import com.secondhand.common.utils.JwtUtil;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.service.TokenRevocationService;
import com.secondhand.module.user.service.UserCacheService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * JWT 认证过滤器 — 含动态权限校验（token 版本号 + 用户状态）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private final TokenRevocationService tokenRevocationService;
    private final UserCacheService userCacheService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);

        if (StringUtils.hasText(token) && JwtUtil.validateToken(jwtSecret, token)) {
            try {
                Claims claims = JwtUtil.parseClaims(jwtSecret, token);

                Long userId = claims.get("userId", Long.class);
                String username = claims.getSubject();
                String role = claims.get("role", String.class);
                Object tvObj = claims.get("tokenVersion");
                long tokenVersion = tvObj != null ? ((Number) tvObj).longValue() : 0L;

                // 1. 校验 token 版本号（登出/被封禁后版本号递增，旧 token 失效）
                if (!tokenRevocationService.isTokenValid(userId, tokenVersion)) {
                    log.warn("Token 已被吊销: userId={}, tokenVersion={}", userId, tokenVersion);
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                // 2. 校验用户状态（Redis 缓存优先，穿透防 DB 压力）
                User user = userCacheService.getById(userId);
                if (user == null || user.getStatus() == 0) {
                    log.warn("用户不可用: userId={}, status={}", userId, user != null ? user.getStatus() : "null");
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request, response);
                    return;
                }

                List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                        new SimpleGrantedAuthority("ROLE_" + role)
                );

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(username, null, authorities);
                authentication.setDetails(userId);

                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (Exception e) {
                log.warn("JWT 解析失败，跳过认证: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
