package com.secondhand.module.product.service;

import com.secondhand.module.product.vo.ProductBehaviorVO;
import com.secondhand.module.product.vo.ProductVO;

import java.util.List;

/**
 * 推荐服务接口
 */
public interface RecommendationService {

    /**
     * 热门商品（基于 Redis ZSET 热度排序）
     */
    List<ProductVO> getHotProducts(Integer limit);

    /**
     * 个性化推荐（基于用户浏览/收藏/点赞的分类偏好）
     */
    List<ProductVO> getGuessProducts(Integer limit);

    /**
     * 获取商品行为统计
     */
    ProductBehaviorVO getProductBehavior(Long productId);
}
