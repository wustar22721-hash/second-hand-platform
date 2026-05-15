package com.secondhand.module.message.websocket;

import com.secondhand.common.constant.RedisKeys;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Gauge;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * WebSocket 会话管理器 — 维护 userId → WebSocketSession 映射 + Redis 在线状态 + 定时僵尸清理
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketSessionManager {

    private final RedisTemplate<String, Object> redisTemplate;
    private final MeterRegistry meterRegistry;

    /** 用户 → WebSocket 连接 */
    private static final Map<Long, WebSocketSession> SESSION_MAP = new ConcurrentHashMap<>();
    private final AtomicInteger activeGauge = new AtomicInteger(0);

    @PostConstruct
    public void registerGauge() {
        Gauge.builder("websocket.active.connections", activeGauge, AtomicInteger::get)
                .description("当前 WebSocket 活跃连接数")
                .register(meterRegistry);
    }

    private static final long ONLINE_TTL_SECONDS = 300L; // 5分钟

    // ==================== 连接管理 ====================

    /**
     * 用户上线
     */
    public void userOnline(Long userId, WebSocketSession session) {
        SESSION_MAP.put(userId, session);
        redisTemplate.opsForValue().set(RedisKeys.onlineUser(userId), "1", ONLINE_TTL_SECONDS, TimeUnit.SECONDS);
        activeGauge.set(SESSION_MAP.size());
        log.info("用户上线: userId={}, totalSessions={}", userId, SESSION_MAP.size());
    }

    /**
     * 用户下线
     */
    public void userOffline(Long userId) {
        SESSION_MAP.remove(userId);
        redisTemplate.delete(RedisKeys.onlineUser(userId));
        activeGauge.set(SESSION_MAP.size());
        log.info("用户下线: userId={}, totalSessions={}", userId, SESSION_MAP.size());
    }

    /**
     * 心跳续期
     */
    public void heartbeat(Long userId) {
        redisTemplate.expire(RedisKeys.onlineUser(userId), ONLINE_TTL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 获取用户 WebSocket 会话
     */
    public WebSocketSession getSession(Long userId) {
        return SESSION_MAP.get(userId);
    }

    /**
     * 用户是否在线（Redis 判断）
     */
    public boolean isOnline(Long userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(RedisKeys.onlineUser(userId)));
    }

    // ==================== 定时僵尸清理 ====================

    /**
     * 每 60 秒清理僵尸会话：连接已关闭 或 Redis 心跳超时
     */
    @Scheduled(fixedRate = 60_000)
    public void cleanZombieSessions() {
        int removed = 0;
        for (Map.Entry<Long, WebSocketSession> entry : SESSION_MAP.entrySet()) {
            Long userId = entry.getKey();
            WebSocketSession session = entry.getValue();

            // 条件1: WebSocket 连接已关闭
            if (!session.isOpen()) {
                SESSION_MAP.remove(userId);
                redisTemplate.delete(RedisKeys.onlineUser(userId));
                removed++;
                log.debug("清理已关闭会话: userId={}", userId);
                continue;
            }

            // 条件2: Redis 心跳已过期（5分钟内无心跳）
            if (!isOnline(userId)) {
                SESSION_MAP.remove(userId);
                try { session.close(); } catch (Exception ignored) {}
                removed++;
                log.debug("清理心跳超时会话: userId={}", userId);
            }
        }
        if (removed > 0) {
            log.info("僵尸会话清理完成: removed={}, remaining={}", removed, SESSION_MAP.size());
        }
    }

    /**
     * 获取当前连接数（监控用）
     */
    public int getActiveSessionCount() {
        return SESSION_MAP.size();
    }
}
