package com.secondhand.config.actuator;

import com.secondhand.module.message.websocket.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * WebSocket 在线数健康指标
 */
@Component
@RequiredArgsConstructor
public class WebSocketHealthIndicator implements HealthIndicator {

    private final WebSocketSessionManager sessionManager;

    @Override
    public Health health() {
        int count = sessionManager.getActiveSessionCount();
        return Health.up()
                .withDetail("activeConnections", count)
                .build();
    }
}
