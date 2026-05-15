package com.secondhand.module.product.vo;

import com.secondhand.module.user.vo.UserVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品详情视图（包含卖家信息和分类名称）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品详情视图")
public class ProductDetailVO {

    @Schema(description = "商品ID")
    private Long id;

    @Schema(description = "商品标题")
    private String title;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "分类ID")
    private Integer categoryId;

    @Schema(description = "分类名称")
    private String categoryName;

    @Schema(description = "售价")
    private BigDecimal price;

    @Schema(description = "原价")
    private BigDecimal originalPrice;

    @Schema(description = "新旧程度")
    private Integer conditionLevel;

    @Schema(description = "图片URL列表")
    private List<String> images;

    @Schema(description = "封面图URL")
    private String coverImage;

    @Schema(description = "状态：0待审核 1在售 2已售出 3已下架")
    private Integer status;

    @Schema(description = "浏览次数")
    private Integer viewCount;

    @Schema(description = "收藏次数")
    private Integer likeCount;

    @Schema(description = "商品所在地")
    private String location;

    @Schema(description = "标签")
    private String tags;

    @Schema(description = "卖家信息")
    private UserVO seller;

    @Schema(description = "发布时间")
    private LocalDateTime createdAt;
}
