package com.secondhand.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 应用配置中心 — 统一管理所有业务参数（application.yml → app: 节点下）
 *
 * <pre>
 * 使用: @Autowired AppProperties appProperties;
 *       appProperties.getJwt().getAccessTokenExpire();
 * </pre>
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** JWT 配置 */
    private Jwt jwt = new Jwt();

    /** MQ 配置 */
    private Mq mq = new Mq();

    /** 风控阈值 */
    private Risk risk = new Risk();

    /** 热度权重 */
    private HotScore hotScore = new HotScore();

    /** 文件上传 */
    private Upload upload = new Upload();

    /** 缓存 TTL */
    private Cache cache = new Cache();

    // ==================== 嵌套类 ====================

    @Data
    public static class Jwt {
        /** Access Token 有效期（毫秒），默认 2 小时 */
        private long accessTokenExpire = 2 * 60 * 60 * 1000L;
        /** Refresh Token 有效期（毫秒），默认 7 天 */
        private long refreshTokenExpire = 7 * 24 * 60 * 60 * 1000L;
    }

    @Data
    public static class Mq {
        /** 消费者最大重试次数 */
        private int maxRetry = 3;
        /** 订单超时取消延迟（毫秒），默认 30 分钟 */
        private long orderDelayMs = 30 * 60 * 1000L;
    }

    @Data
    public static class Risk {
        /** 1 分钟内最大消息数 */
        private int messageLimit = 20;
        /** 消息限流窗口（秒） */
        private int messageWindow = 60;
        /** 1 小时内最大发布商品数 */
        private int publishLimit = 10;
        /** 发布限流窗口（秒） */
        private int publishWindow = 3600;
        /** 5 分钟内最大登录失败次数 */
        private int loginFailLimit = 5;
        /** 登录失败窗口（秒） */
        private int loginFailWindow = 300;
    }

    @Data
    public static class HotScore {
        /** 浏览权重 */
        private int browseWeight = 1;
        /** 点赞权重 */
        private int likeWeight = 3;
        /** 收藏权重 */
        private int favoriteWeight = 5;
        /** 成交权重 */
        private int purchaseWeight = 20;
    }

    @Data
    public static class Upload {
        /** 最大文件大小（字节） */
        private long maxFileSize = 5 * 1024 * 1024L;
        /** 允许的图片类型 */
        private List<String> allowedImageTypes = List.of("image/jpeg", "image/jpg", "image/png", "image/webp");
    }

    @Data
    public static class Cache {
        /** 用户状态缓存 TTL（秒） */
        private long userStatusTtl = 60L;
        /** WebSocket 在线心跳 TTL（秒） */
        private long onlineTtl = 300L;
        /** 浏览去重锁 TTL（秒） */
        private long browseLockTtl = 86400L;
        /** 分类偏好缓存 TTL（秒） */
        private long categoryPrefTtl = 2592000L;
        /** Token 版本号最大保存时间（秒） */
        private long tokenVersionMaxAge = 7 * 24 * 60 * 60L;
    }
}
