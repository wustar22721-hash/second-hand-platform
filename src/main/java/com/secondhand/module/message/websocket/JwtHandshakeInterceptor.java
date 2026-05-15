package com.secondhand.module.message.websocket;

import com.secondhand.common.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手拦截器 — 从请求参数中提取 JWT 并解析用户身份
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        // 从 URL 参数中获取 token
        String token = null;
        if (request instanceof ServletServerHttpRequest servletRequest) {
            HttpServletRequest httpRequest = servletRequest.getServletRequest();
            token = httpRequest.getParameter("token");
        }

        if (!StringUtils.hasText(token)) {
            log.warn("WebSocket 握手失败: Token 缺失");
            return false;
        }

        try {
            Claims claims = JwtUtil.parseClaims(jwtSecret, token);
            Long userId = claims.get("userId", Long.class);
            String username = claims.getSubject();

            // 将用户信息存入 WebSocket 会话属性
            attributes.put("userId", userId);
            attributes.put("username", username);

            log.info("WebSocket 握手成功: userId={}", userId);
            return true;
        } catch (Exception e) {
            log.warn("WebSocket 握手失败: Token 解析异常, {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
