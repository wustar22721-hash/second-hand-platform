package com.secondhand.module.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.BrowseHistoryMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.BrowseHistoryService;
import com.secondhand.module.product.service.FavoriteService;
import com.secondhand.module.product.service.ProductLikeService;
import com.secondhand.module.product.service.RecommendationService;
import com.secondhand.module.product.vo.ProductBehaviorVO;
import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 推荐服务实现 — 基于 Redis 热度 + 用户分类偏好
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final FavoriteService favoriteService;
    private final ProductLikeService productLikeService;
    private final BrowseHistoryMapper browseHistoryMapper;

    private static final String HOT_PRODUCT_ZSET = "hot:product:zset";
    private static final String USER_CATEGORY_PREF = "user:category:preference:";

    // ==================== 热门商品 ====================

    @Override
    public List<ProductVO> getHotProducts(Integer limit) {
        // 从 Redis ZSET 获取热度最高的商品ID（倒序）
        Set<Object> hotIds = redisTemplate.opsForZSet()
                .reverseRange(HOT_PRODUCT_ZSET, 0, limit != null ? limit - 1 : 19);

        if (hotIds == null || hotIds.isEmpty()) {
            // 冷启动：返回最新在售商品
            List<Product> products = productMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStatus, 1)
                            .orderByDesc(Product::getViewCount)
                            .last("LIMIT " + (limit != null ? limit : 20))
            );
            return products.stream().map(this::toProductVO).collect(Collectors.toList());
        }

        List<Long> productIds = hotIds.stream()
                .map(Object::toString)
                .map(Long::parseLong)
                .collect(Collectors.toList());

        List<Product> products = productMapper.selectBatchIds(productIds)
                .stream()
                .filter(p -> p.getStatus() == 1)
                .collect(Collectors.toList());

        // 按热度排序
        Map<Long, Product> productMap = products.stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        return productIds.stream()
                .map(productMap::get)
                .filter(Objects::nonNull)
                .map(this::toProductVO)
                .collect(Collectors.toList());
    }

    // ==================== 个性化推荐 ====================

    @Override
    public List<ProductVO> getGuessProducts(Integer limit) {
        Long userId = getCurrentUserIdOrNull();
        if (userId == null) {
            return getHotProducts(limit);
        }

        // 1. 查找用户最常浏览的分类
        String prefKey = USER_CATEGORY_PREF + userId;
        Set<Object> topCategories = redisTemplate.opsForZSet()
                .reverseRange(prefKey, 0, 2); // Top 3 categories

        // 2. 从这些分类中选热门商品
        List<Product> candidates;
        if (topCategories != null && !topCategories.isEmpty()) {
            List<Integer> categoryIds = topCategories.stream()
                    .map(Object::toString).map(Integer::parseInt).collect(Collectors.toList());

            candidates = productMapper.selectList(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getStatus, 1)
                            .in(Product::getCategoryId, categoryIds)
                            .orderByDesc(Product::getViewCount)
                            .orderByDesc(Product::getLikeCount)
                            .last("LIMIT " + (limit != null ? limit : 10))
            );
        } else {
            // 无偏好数据，返回热门
            return getHotProducts(limit);
        }

        // 3. 排除已浏览过的商品
        Set<Long> browsedIds = getRecentlyBrowsedProductIds(userId);
        candidates = candidates.stream()
                .filter(p -> !browsedIds.contains(p.getId()))
                .collect(Collectors.toList());

        return candidates.stream()
                .limit(limit != null ? limit : 10)
                .map(this::toProductVO)
                .collect(Collectors.toList());
    }

    // ==================== 行为统计 ====================

    @Override
    public ProductBehaviorVO getProductBehavior(Long productId) {
        Long userId = getCurrentUserIdOrNull();

        boolean isLiked = false;
        boolean isFavorited = false;
        if (userId != null) {
            isLiked = productLikeService.isLiked(userId, productId);
            isFavorited = favoriteService.isFavorited(userId, productId);
        }

        // 从 Redis 获取热度分数
        Double hotScore = redisTemplate.opsForZSet().score(HOT_PRODUCT_ZSET, String.valueOf(productId));
        if (hotScore == null) hotScore = 0.0;

        Product product = productMapper.selectById(productId);

        return ProductBehaviorVO.builder()
                .productId(productId)
                .isLiked(isLiked)
                .isFavorited(isFavorited)
                .browseCount(product != null ? product.getViewCount().longValue() : 0L)
                .likeCount(product != null ? product.getLikeCount().longValue() : 0L)
                .favoriteCount(product != null ? product.getLikeCount().longValue() : 0L) // likeCount ≈ favoriteCount
                .hotScore(hotScore)
                .build();
    }

    // ==================== 内部方法 ====================

    private ProductVO toProductVO(Product p) {
        return ProductVO.builder()
                .id(p.getId()).title(p.getTitle()).price(p.getPrice())
                .originalPrice(p.getOriginalPrice()).coverImage(p.getCoverImage())
                .conditionLevel(p.getConditionLevel()).location(p.getLocation())
                .likeCount(p.getLikeCount()).viewCount(p.getViewCount())
                .images(p.getImages()).tags(p.getTags()).createdAt(p.getCreatedAt())
                .build();
    }

    private Long getCurrentUserIdOrNull() {
        try {
            Object details = SecurityContextHolder.getContext().getAuthentication().getDetails();
            if (details instanceof Long) return (Long) details;
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername,
                    SecurityContextHolder.getContext().getAuthentication().getName()));
            return user != null ? user.getId() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private Set<Long> getRecentlyBrowsedProductIds(Long userId) {
        List<com.secondhand.module.product.entity.BrowseHistory> history = browseHistoryMapper.selectList(
                new LambdaQueryWrapper<com.secondhand.module.product.entity.BrowseHistory>()
                        .eq(com.secondhand.module.product.entity.BrowseHistory::getUserId, userId)
                        .orderByDesc(com.secondhand.module.product.entity.BrowseHistory::getCreatedAt)
                        .last("LIMIT 50")
        );
        return history.stream()
                .map(com.secondhand.module.product.entity.BrowseHistory::getProductId)
                .collect(Collectors.toSet());
    }
}
