package com.secondhand.module.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.module.product.entity.ProductLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 点赞 Mapper
 */
@Mapper
public interface ProductLikeMapper extends BaseMapper<ProductLike> {
}
