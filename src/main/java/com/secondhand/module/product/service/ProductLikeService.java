package com.secondhand.module.product.service;

/**
 * 点赞服务接口
 */
public interface ProductLikeService {

    /**
     * 切换点赞状态：已点赞则取消，未点赞则新增
     */
    boolean toggleLike(Long productId);

    /**
     * 是否已点赞
     */
    boolean isLiked(Long userId, Long productId);
}
