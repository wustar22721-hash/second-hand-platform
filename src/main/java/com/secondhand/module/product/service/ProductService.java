package com.secondhand.module.product.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.product.dto.ProductPublishDTO;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.dto.ProductUpdateDTO;
import com.secondhand.module.product.vo.CategoryVO;
import com.secondhand.module.product.vo.ProductDetailVO;
import com.secondhand.module.product.vo.ProductVO;

import java.util.List;

/**
 * 商品服务接口
 */
public interface ProductService {

    /**
     * 发布商品
     */
    void publishProduct(ProductPublishDTO dto);

    /**
     * 编辑商品
     */
    void updateProduct(Long productId, ProductUpdateDTO dto);

    /**
     * 逻辑删除商品
     */
    void deleteProduct(Long productId);

    /**
     * 获取商品详情
     */
    ProductDetailVO getProductDetail(Long productId);

    /**
     * 分页查询商品列表
     */
    PageResult<ProductVO> getProductList(ProductQueryDTO query);

    /**
     * 获取当前用户的商品列表
     */
    PageResult<ProductVO> getMyProducts(Integer pageNum, Integer pageSize);

    /**
     * 修改商品状态（上架/下架/标记售出）
     */
    void updateProductStatus(Long productId, Integer status);

    /**
     * 获取分类树
     */
    List<CategoryVO> getCategoryTree();
}
