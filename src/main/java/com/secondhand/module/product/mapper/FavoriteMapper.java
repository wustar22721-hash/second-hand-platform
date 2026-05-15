package com.secondhand.module.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.module.product.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 收藏 Mapper
 */
@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {
}
