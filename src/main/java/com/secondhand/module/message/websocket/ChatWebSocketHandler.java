package com.secondhand.module.message.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * 聊天 WebSocket 处理器 — 管理连接生命周期，转发消息给目标用户
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final WebSocketSessionManager sessionManager;
    private final ObjectMapper objectMapper;

    // ==================== 连接管理 ====================

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessionManager.userOnline(userId, session);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessionManager.userOffline(userId);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket 传输错误: userId={}, error={}",
                session.getAttributes().get("userId"), exception.getMessage());
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessionManager.userOffline(userId);
        }
    }

    // ==================== 消息处理 ====================

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long userId = (Long) session.getAttributes().get("userId");

        // 心跳续期
        sessionManager.heartbeat(userId);

        // 解析收到的消息
        JsonNode jsonNode = objectMapper.readTree(message.getPayload());
        String type = jsonNode.has("type") ? jsonNode.get("type").asText() : "";

        if ("PING".equals(type)) {
            // 心跳响应
            session.sendMessage(new TextMessage("{\"type\":\"PONG\"}"));
        }
    }

    // ==================== 消息推送工具 ====================

    /**
     * 推送消息到指定用户
     */
    public void pushMessage(Long userId, String jsonMessage) {
        WebSocketSession targetSession = sessionManager.getSession(userId);
        if (targetSession != null && targetSession.isOpen()) {
            try {
                targetSession.sendMessage(new TextMessage(jsonMessage));
            } catch (Exception e) {
                log.error("推送消息失败: userId={}, error={}", userId, e.getMessage());
            }
        } else {
            log.debug("用户不在线，跳过实时推送: userId={}", userId);
        }
    }
}
