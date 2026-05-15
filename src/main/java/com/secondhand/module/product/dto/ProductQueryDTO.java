package com.secondhand.module.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 商品查询参数（支持分页、筛选、排序）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品查询参数")
public class ProductQueryDTO {

    @Schema(description = "搜索关键词")
    private String keyword;

    @Schema(description = "分类ID")
    private Integer categoryId;

    @Schema(description = "最低价格")
    private BigDecimal minPrice;

    @Schema(description = "最高价格")
    private BigDecimal maxPrice;

    @Schema(description = "新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹")
    private Integer conditionLevel;

    @Schema(description = "商品所在地")
    private String location;

    @Schema(description = "标签（逗号分隔）")
    private String tags;

    @Schema(description = "页码，默认1", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页大小，默认10", example = "10")
    private Integer pageSize = 10;

    @Schema(description = "排序方式：latest(最新) priceAsc(价格升序) priceDesc(价格降序) views(浏览量)", example = "latest")
    private String sortBy = "latest";
}
