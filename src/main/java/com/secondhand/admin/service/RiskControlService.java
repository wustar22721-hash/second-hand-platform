package com.secondhand.admin.service;

import com.secondhand.admin.entity.RiskLog;
import com.secondhand.admin.mapper.RiskLogMapper;
import com.secondhand.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 风控服务 — Redis 滑动窗口限流
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskControlService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final RiskLogMapper riskLogMapper;

    private static final String RISK_MSG = "risk:user:msg:";
    private static final String RISK_PUBLISH = "risk:user:publish:";
    private static final String RISK_LOGIN = "risk:user:login:";

    /** 1分钟最大20条消息 */
    private static final int MSG_MAX = 20;
    private static final int MSG_WINDOW = 60;

    /** 1小时最大10个商品 */
    private static final int PUBLISH_MAX = 10;
    private static final int PUBLISH_WINDOW = 3600;

    /** 5分钟最大5次登录失败 */
    private static final int LOGIN_MAX = 5;
    private static final int LOGIN_WINDOW = 300;

    /**
     * 检查消息发送频率
     */
    public void checkMessageRate(Long userId) {
        String key = RISK_MSG + userId;
        Long count = redisTemplate.opsForList().size(key);
        if (count != null && count >= MSG_MAX) {
            log.warn("消息发送频率过高: userId={}", userId);
            saveRiskLog(userId, "MSG_FREQ", "1分钟内发送" + count + "条消息");
            throw new BusinessException(429, "发送消息过于频繁，请稍后再试");
        }
        redisTemplate.opsForList().leftPush(key, System.currentTimeMillis());
        redisTemplate.expire(key, MSG_WINDOW, TimeUnit.SECONDS);
        // 修剪多余元素
        redisTemplate.opsForList().trim(key, 0, MSG_MAX);
    }

    /**
     * 检查商品发布频率
     */
    public void checkPublishRate(Long userId) {
        String key = RISK_PUBLISH + userId;
        Long count = redisTemplate.opsForList().size(key);
        if (count != null && count >= PUBLISH_MAX) {
            log.warn("商品发布频率过高: userId={}", userId);
            saveRiskLog(userId, "PUBLISH_FREQ", "1小时内发布" + count + "个商品");
            throw new BusinessException(429, "发布商品过于频繁，请稍后再试");
        }
        redisTemplate.opsForList().leftPush(key, System.currentTimeMillis());
        redisTemplate.expire(key, PUBLISH_WINDOW, TimeUnit.SECONDS);
        redisTemplate.opsForList().trim(key, 0, PUBLISH_MAX);
    }

    /**
     * 记录登录失败，触发限制
     */
    public void recordLoginFailure(Long userId) {
        String key = RISK_LOGIN + userId;
        redisTemplate.opsForList().leftPush(key, System.currentTimeMillis());
        redisTemplate.expire(key, LOGIN_WINDOW, TimeUnit.SECONDS);
    }

    /**
     * 检查登录是否被风控限制
     */
    public void checkLoginRate(Long userId) {
        String key = RISK_LOGIN + userId;
        Long count = redisTemplate.opsForList().size(key);
        if (count != null && count >= LOGIN_MAX) {
            log.warn("登录失败次数过多: userId={}", userId);
            saveRiskLog(userId, "LOGIN_FAIL", "5分钟内失败" + count + "次");
            throw new BusinessException(429, "登录失败次数过多，请5分钟后再试");
        }
    }

    private void saveRiskLog(Long userId, String riskType, String detail) {
        RiskLog log = RiskLog.builder()
                .userId(userId).riskType(riskType).detail(detail)
                .createdAt(LocalDateTime.now()).build();
        riskLogMapper.insert(log);
    }
}
