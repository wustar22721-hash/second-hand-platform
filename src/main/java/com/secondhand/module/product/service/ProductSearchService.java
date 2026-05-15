package com.secondhand.module.product.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.vo.ProductVO;

/**
 * 商品 ES 搜索服务接口
 */
public interface ProductSearchService {

    /**
     * 创建 ES 索引（包含 IK 分词 mapping）
     */
    void createIndex();

    /**
     * 删除 ES 索引
     */
    void deleteIndex();

    /**
     * 全量重建索引（从 MySQL 同步所有在售商品到 ES）
     */
    void rebuildIndex();

    /**
     * 写入/更新 ES 中的单个商品文档
     */
    void saveProductDocument(Long productId);

    /**
     * 删除 ES 中的单个商品文档
     */
    void deleteProductDocument(Long productId);

    /**
     * 搜索商品（支持高亮、筛选、排序、分页）
     */
    PageResult<ProductVO> searchProducts(ProductQueryDTO query);
}
