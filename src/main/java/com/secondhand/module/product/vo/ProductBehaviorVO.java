package com.secondhand.module.product.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品行为统计视图
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品行为统计视图")
public class ProductBehaviorVO {

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "当前用户是否已点赞")
    private Boolean isLiked;

    @Schema(description = "当前用户是否已收藏")
    private Boolean isFavorited;

    @Schema(description = "浏览总数")
    private Long browseCount;

    @Schema(description = "点赞总数")
    private Long likeCount;

    @Schema(description = "收藏总数")
    private Long favoriteCount;

    @Schema(description = "热度分数")
    private Double hotScore;
}
