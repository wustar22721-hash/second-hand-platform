package com.secondhand.module.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品编辑请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品编辑请求")
public class ProductUpdateDTO {

    @Size(min = 2, max = 200, message = "标题长度必须为2-200字符")
    @Schema(description = "商品标题")
    private String title;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "分类ID")
    private Integer categoryId;

    @DecimalMin(value = "0.01", message = "价格必须大于0")
    @Schema(description = "售价")
    private BigDecimal price;

    @Schema(description = "原价")
    private BigDecimal originalPrice;

    @Schema(description = "新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹")
    private Integer conditionLevel;

    @Size(max = 9, message = "图片最多9张")
    @Schema(description = "图片URL列表")
    private List<String> images;

    @Schema(description = "封面图URL")
    private String coverImage;

    @Schema(description = "商品所在地")
    private String location;

    @Schema(description = "标签（逗号分隔）")
    private String tags;
}
