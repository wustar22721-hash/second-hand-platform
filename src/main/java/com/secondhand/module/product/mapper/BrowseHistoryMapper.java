package com.secondhand.module.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.module.product.entity.BrowseHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 浏览历史 Mapper
 */
@Mapper
public interface BrowseHistoryMapper extends BaseMapper<BrowseHistory> {
}
