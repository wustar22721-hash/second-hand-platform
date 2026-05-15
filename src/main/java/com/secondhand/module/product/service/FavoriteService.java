package com.secondhand.module.product.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.product.vo.ProductVO;

/**
 * 收藏服务接口
 */
public interface FavoriteService {

    /**
     * 切换收藏状态：已收藏则取消，未收藏则新增
     */
    boolean toggleFavorite(Long productId);

    /**
     * 是否已收藏
     */
    boolean isFavorited(Long userId, Long productId);

    /**
     * 我的收藏列表
     */
    PageResult<ProductVO> getFavoriteList(Integer pageNum, Integer pageSize);
}
