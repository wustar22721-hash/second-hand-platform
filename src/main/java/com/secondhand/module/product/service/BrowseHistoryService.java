package com.secondhand.module.product.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.product.vo.ProductVO;

/**
 * 浏览历史服务接口
 */
public interface BrowseHistoryService {

    /**
     * 记录浏览历史（商品详情被查看时调用）
     */
    void recordBrowse(Long userId, Long productId);

    /**
     * 获取浏览历史列表
     */
    PageResult<ProductVO> getHistoryList(Integer pageNum, Integer pageSize);
}
