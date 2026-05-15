package com.secondhand.module.user.service;

import com.secondhand.common.constant.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Token 吊销服务（Redis 版）
 * 用户登出/被封禁/改密码时递增 tokenVersion，已签发的 Token 立即失效
 */
@Service
@RequiredArgsConstructor
public class TokenRevocationService {

    private final RedisTemplate<String, Object> redisTemplate;

    /** 版本号最长保存时间（与 refresh_token 对齐） */
    private static final long MAX_AGE = 7 * 24 * 60 * 60L;

    /**
     * 获取当前版本号（默认 0）
     */
    public long getVersion(Long userId) {
        Object ver = redisTemplate.opsForValue().get(RedisKeys.tokenVersion(userId));
        return ver != null ? Long.parseLong(ver.toString()) : 0L;
    }

    /**
     * 递增版本号 → 所有旧 Token 立即失效
     */
    public long revoke(Long userId) {
        String key = RedisKeys.tokenVersion(userId);
        Long newVer = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, MAX_AGE, TimeUnit.SECONDS);
        return newVer != null ? newVer : 1L;
    }

    /**
     * 校验 Token 版本是否匹配
     */
    public boolean isTokenValid(Long userId, long tokenVersion) {
        return tokenVersion >= getVersion(userId);
    }
}
