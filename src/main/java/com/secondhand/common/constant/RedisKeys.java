package com.secondhand.common.constant;

/**
 * Redis Key 常量（统一管理所有 Key 模式，禁止在业务代码中硬编码字符串）
 *
 * <pre>
 * 命名规范：PREFIX = 前缀（不含变量后缀）
 *          key(args)  = 静态方法，拼接完整 Key
 * </pre>
 */
public final class RedisKeys {

    private RedisKeys() {}

    // ==================== 用户缓存 ====================

    /** JWT Filter 用户状态缓存（60s TTL） */
    public static final String USER_CACHE_PREFIX = "user:cache:";

    public static String userCache(Long userId) { return USER_CACHE_PREFIX + userId; }

    // ==================== 认证 Token ====================

    /** Refresh Token 存储 Key */
    public static final String REFRESH_TOKEN_PREFIX = "refresh_token:";
    /** Token 版本号（用于吊销） */
    public static final String TOKEN_VERSION_PREFIX = "token:version:";

    public static String refreshToken(Long userId) { return REFRESH_TOKEN_PREFIX + userId; }
    public static String tokenVersion(Long userId) { return TOKEN_VERSION_PREFIX + userId; }

    // ==================== 在线状态 ====================

    /** WebSocket 在线标记 */
    public static final String ONLINE_USER_PREFIX = "online:user:";

    public static String onlineUser(Long userId) { return ONLINE_USER_PREFIX + userId; }

    // ==================== 商品热度 ====================

    /** 商品热度排行榜（ZSET，member=productId，score=热度分） */
    public static final String HOT_PRODUCT_ZSET = "hot:product:zset";

    // ==================== 浏览 & 偏好 ====================

    /** 浏览去重锁（24h TTL，防重复计数） */
    public static final String BROWSE_LOCK_PREFIX = "browse:lock:";
    /** 用户分类偏好（ZSET，member=categoryId，score=累计权重） */
    public static final String USER_CATEGORY_PREF_PREFIX = "user:category:preference:";

    public static String browseLock(Long userId, Long productId, String date) {
        return BROWSE_LOCK_PREFIX + userId + ":" + productId + ":" + date;
    }
    public static String userCategoryPreference(Long userId) { return USER_CATEGORY_PREF_PREFIX + userId; }

    // ==================== 敏感词 ====================

    /** 敏感词集合（SET） */
    public static final String SENSITIVE_WORDS_SET = "sensitive:words";

    // ==================== 风控限流（滑动窗口 LIST） ====================

    public static final String RISK_MSG_PREFIX = "risk:user:msg:";
    public static final String RISK_PUBLISH_PREFIX = "risk:user:publish:";
    public static final String RISK_LOGIN_PREFIX = "risk:user:login:";

    public static String riskMsg(Long userId) { return RISK_MSG_PREFIX + userId; }
    public static String riskPublish(Long userId) { return RISK_PUBLISH_PREFIX + userId; }
    public static String riskLogin(Long userId) { return RISK_LOGIN_PREFIX + userId; }
}
