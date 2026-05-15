package com.secondhand.module.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.product.entity.BrowseHistory;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.BrowseHistoryMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.BrowseHistoryService;
import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 浏览历史服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BrowseHistoryServiceImpl implements BrowseHistoryService {

    private final BrowseHistoryMapper browseHistoryMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String HOT_PRODUCT_ZSET = "hot:product:zset";
    private static final String BROWSE_LOCK_PREFIX = "browse:lock:";

    @Override
    public void recordBrowse(Long userId, Long productId) {
        // 去重：同一用户一天内重复浏览同一商品只记录一次
        String lockKey = BROWSE_LOCK_PREFIX + userId + ":" + productId + ":" + LocalDate.now();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", 24, TimeUnit.HOURS);
        if (Boolean.FALSE.equals(locked)) {
            // 今天已记录过，仅增加热度
            redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), 0.1);
            return;
        }

        // 写入浏览历史
        BrowseHistory history = BrowseHistory.builder()
                .userId(userId).productId(productId).build();
        browseHistoryMapper.insert(history);

        // Redis 热度 +1
        redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), 1);

        // 记录用户分类偏好
        Product product = productMapper.selectById(productId);
        if (product != null) {
            String prefKey = "user:category:preference:" + userId;
            redisTemplate.opsForZSet().incrementScore(prefKey, String.valueOf(product.getCategoryId()), 1);
            redisTemplate.expire(prefKey, 30, TimeUnit.DAYS);
        }
    }

    @Override
    public PageResult<ProductVO> getHistoryList(Integer pageNum, Integer pageSize) {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<BrowseHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BrowseHistory::getUserId, userId).orderByDesc(BrowseHistory::getCreatedAt);

        Page<BrowseHistory> page = new Page<>(pageNum, pageSize);
        Page<BrowseHistory> resultPage = browseHistoryMapper.selectPage(page, wrapper);

        List<ProductVO> voList = resultPage.getRecords().stream()
                .map(h -> {
                    Product product = productMapper.selectById(h.getProductId());
                    if (product == null) return null;
                    return buildProductVO(product);
                })
                .filter(vo -> vo != null)
                .collect(Collectors.toList());

        return PageResult.<ProductVO>builder()
                .records(voList)
                .total(resultPage.getTotal())
                .size(resultPage.getSize())
                .current(resultPage.getCurrent())
                .pages(resultPage.getPages())
                .build();
    }

    private ProductVO buildProductVO(Product p) {
        return ProductVO.builder()
                .id(p.getId()).title(p.getTitle()).price(p.getPrice())
                .originalPrice(p.getOriginalPrice()).coverImage(p.getCoverImage())
                .conditionLevel(p.getConditionLevel()).location(p.getLocation())
                .likeCount(p.getLikeCount()).viewCount(p.getViewCount())
                .images(p.getImages()).tags(p.getTags()).createdAt(p.getCreatedAt())
                .build();
    }

    private Long getCurrentUserId() {
        Object details = SecurityContextHolder.getContext().getAuthentication().getDetails();
        if (details instanceof Long) return (Long) details;
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername,
                SecurityContextHolder.getContext().getAuthentication().getName()));
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        return user.getId();
    }
}
