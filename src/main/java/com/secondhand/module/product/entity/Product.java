package com.secondhand.module.product.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.secondhand.common.utils.JacksonTypeHandler;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName(value = "t_product", autoResultMap = true)
public class Product {

    /** 商品ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 卖家用户ID */
    private Long sellerId;

    /** 商品标题 */
    private String title;

    /** 商品描述 */
    private String description;

    /** 分类ID */
    private Integer categoryId;

    /** 售价 */
    private BigDecimal price;

    /** 原价 */
    private BigDecimal originalPrice;

    /** 新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹 */
    private Integer conditionLevel;

    /** 图片URL列表（JSON数组，使用 JacksonTypeHandler 自动解析） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;

    /** 封面图URL */
    private String coverImage;

    /** 状态：0待审核 1在售 2已售出 3已下架 */
    private Integer status;

    /** 浏览次数 */
    private Integer viewCount;

    /** 收藏次数 */
    private Integer likeCount;

    /** 商品所在地 */
    private String location;

    /** 标签，逗号分隔 */
    private String tags;

    /** 创建时间（自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（自动填充） */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
