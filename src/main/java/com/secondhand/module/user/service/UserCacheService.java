package com.secondhand.module.user.service;

import com.secondhand.common.constant.RedisKeys;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 用户信息缓存服务 — 减少 JWT Filter 对 DB 的频繁查询
 *
 * 缓存策略:
 *   - 读取: cache first, miss → DB → 回填缓存(60s TTL)
 *   - 失效: 封禁/解封/修改信息时主动删除
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserCacheService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserMapper userMapper;

    /** 用户状态缓存 TTL：60 秒 */
    private static final long USER_STATUS_TTL = 60L;

    // ==================== 读缓存 ====================

    /**
     * 获取用户（优先缓存 → 穿透 DB → 回填）
     * @return null 表示用户不存在（缓存标记为 NIL）
     */
    public User getById(Long userId) {
        String key = RedisKeys.userCache(userId);
        // 1. 查缓存
        User cached = (User) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return isNil(cached) ? null : cached;
        }
        // 2. DB 查询
        User user = userMapper.selectById(userId);
        // 3. 回填缓存（null 也存标记防穿透）
        redisTemplate.opsForValue().set(key,
                user != null ? user : nilMarker(),
                USER_STATUS_TTL, TimeUnit.SECONDS);
        log.debug("用户缓存回填: userId={}, exists={}", userId, user != null);
        return user;
    }

    // ==================== 失效 ====================

    public void evict(Long userId) {
        redisTemplate.delete(RedisKeys.userCache(userId));
    }

    // ==================== 标记 null 防穿透 ====================

    private static User nilMarker() {
        User u = new User();
        u.setId(-1L);
        return u;
    }

    private static boolean isNil(User u) {
        return u.getId() != null && u.getId().equals(-1L);
    }
}
