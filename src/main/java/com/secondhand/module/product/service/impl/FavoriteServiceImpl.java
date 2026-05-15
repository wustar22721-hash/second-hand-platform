package com.secondhand.module.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.product.entity.Favorite;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.FavoriteMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.FavoriteService;
import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 收藏服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String HOT_PRODUCT_ZSET = "hot:product:zset";

    @Override
    @Transactional
    public boolean toggleFavorite(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId).eq(Favorite::getProductId, productId);
        Favorite favorite = favoriteMapper.selectOne(wrapper);

        if (favorite != null) {
            // 取消收藏
            favoriteMapper.deleteById(favorite);
            product.setLikeCount(Math.max(0, product.getLikeCount() - 1));
            productMapper.updateById(product);
            redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), -5);
            log.info("取消收藏: userId={}, productId={}", userId, productId);
            return false;
        } else {
            // 新增收藏
            favorite = Favorite.builder().userId(userId).productId(productId).build();
            favoriteMapper.insert(favorite);
            product.setLikeCount(product.getLikeCount() + 1);
            productMapper.updateById(product);
            redisTemplate.opsForZSet().incrementScore(HOT_PRODUCT_ZSET, String.valueOf(productId), 5);
            log.info("新增收藏: userId={}, productId={}", userId, productId);
            return true;
        }
    }

    @Override
    public boolean isFavorited(Long userId, Long productId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId).eq(Favorite::getProductId, productId);
        return favoriteMapper.selectCount(wrapper) > 0;
    }

    @Override
    public PageResult<ProductVO> getFavoriteList(Integer pageNum, Integer pageSize) {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId).orderByDesc(Favorite::getCreatedAt);

        Page<Favorite> page = new Page<>(pageNum, pageSize);
        Page<Favorite> resultPage = favoriteMapper.selectPage(page, wrapper);

        List<ProductVO> voList = resultPage.getRecords().stream()
                .map(fav -> {
                    Product product = productMapper.selectById(fav.getProductId());
                    if (product == null) return null;
                    return ProductVO.builder()
                            .id(product.getId())
                            .title(product.getTitle())
                            .price(product.getPrice())
                            .originalPrice(product.getOriginalPrice())
                            .coverImage(product.getCoverImage())
                            .conditionLevel(product.getConditionLevel())
                            .location(product.getLocation())
                            .likeCount(product.getLikeCount())
                            .viewCount(product.getViewCount())
                            .images(product.getImages())
                            .tags(product.getTags())
                            .createdAt(product.getCreatedAt())
                            .build();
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

    private Long getCurrentUserId() {
        Object details = SecurityContextHolder.getContext().getAuthentication().getDetails();
        if (details instanceof Long) return (Long) details;
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername,
                SecurityContextHolder.getContext().getAuthentication().getName()));
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        return user.getId();
    }
}
