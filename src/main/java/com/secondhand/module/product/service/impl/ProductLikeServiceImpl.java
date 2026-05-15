package com.secondhand.module.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.entity.ProductLike;
import com.secondhand.module.product.mapper.ProductLikeMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.ProductLikeService;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 点赞服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductLikeServiceImpl implements ProductLikeService {

    private final ProductLikeMapper productLikeMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String HOT_PRODUCT_ZSET = "hot:product:zset";

    @Override
    @Transactional
    public boolean toggleLike(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        Long userId = getCurrentUserId();

        LambdaQueryWrapper<ProductLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductLike::getUserId, userId).eq(ProductLike::getProductId, productId);
        ProductLike like = productLikeMapper.selectOne(wrapper);

        if (like != null) {
            // 取消点赞
            productLikeMapper.deleteById(like);
            product.setLikeCount(Math.max(0, product.getLikeCount() - 1));
            productMapper.updateById(product);
            redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), -3);
            log.info("取消点赞: userId={}, productId={}", userId, productId);
            return false;
        } else {
            // 新增点赞
            like = ProductLike.builder().userId(userId).productId(productId).build();
            productLikeMapper.insert(like);
            product.setLikeCount(product.getLikeCount() + 1);
            productMapper.updateById(product);
            redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), 3);
            log.info("新增点赞: userId={}, productId={}", userId, productId);
            return true;
        }
    }

    @Override
    public boolean isLiked(Long userId, Long productId) {
        LambdaQueryWrapper<ProductLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductLike::getUserId, userId).eq(ProductLike::getProductId, productId);
        return productLikeMapper.selectCount(wrapper) > 0;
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
