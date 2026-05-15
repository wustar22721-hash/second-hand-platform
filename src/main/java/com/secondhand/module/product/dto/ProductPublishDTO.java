package com.secondhand.module.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品发布请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "商品发布请求")
public class ProductPublishDTO {

    @NotBlank(message = "商品标题不能为空")
    @Size(min = 2, max = 200, message = "标题长度必须为2-200字符")
    @Schema(description = "商品标题", example = "几乎全新的 iPhone 14 Pro")
    private String title;

    @Schema(description = "商品描述", example = "使用半年，无划痕，配件齐全")
    private String description;

    @NotNull(message = "分类ID不能为空")
    @Schema(description = "分类ID", example = "1")
    private Integer categoryId;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    @Schema(description = "售价", example = "5999.00")
    private BigDecimal price;

    @Schema(description = "原价", example = "7999.00")
    private BigDecimal originalPrice;

    @Schema(description = "新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹", example = "1")
    private Integer conditionLevel;

    @Size(max = 9, message = "图片最多9张")
    @Schema(description = "图片URL列表")
    private List<String> images;

    @Schema(description = "封面图URL")
    private String coverImage;

    @Schema(description = "商品所在地", example = "北京")
    private String location;

    @Schema(description = "标签（逗号分隔）", example = "iPhone,手机,数码")
    private String tags;
}
