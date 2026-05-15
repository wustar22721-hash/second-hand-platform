package com.secondhand.module.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品列表视图
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品列表视图")
public class ProductVO {

    @Schema(description = "商品ID")
    private Long id;

    @Schema(description = "商品标题")
    private String title;

    @Schema(description = "售价")
    private BigDecimal price;

    @Schema(description = "原价")
    private BigDecimal originalPrice;

    @Schema(description = "封面图URL")
    private String coverImage;

    @Schema(description = "新旧程度")
    private Integer conditionLevel;

    @Schema(description = "商品所在地")
    private String location;

    @Schema(description = "收藏次数")
    private Integer likeCount;

    @Schema(description = "浏览次数")
    private Integer viewCount;

    @Schema(description = "图片列表")
    private List<String> images;

    @Schema(description = "标签")
    private String tags;

    @Schema(description = "发布时间")
    private LocalDateTime createdAt;
}
