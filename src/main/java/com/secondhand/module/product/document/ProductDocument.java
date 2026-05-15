package com.secondhand.module.product.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Elasticsearch 商品文档
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "product_index")
public class ProductDocument {

    /** 商品ID */
    @Id
    private Long id;

    /** 商品标题（IK 分词） */
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    /** 商品描述（IK 分词） */
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String description;

    /** 分类ID（精确匹配） */
    @Field(type = FieldType.Integer)
    private Integer categoryId;

    /** 分类名称 */
    @Field(type = FieldType.Keyword)
    private String categoryName;

    /** 售价 */
    @Field(type = FieldType.Double)
    private BigDecimal price;

    /** 新旧程度 */
    @Field(type = FieldType.Integer)
    private Integer conditionLevel;

    /** 封面图 */
    @Field(type = FieldType.Keyword, index = false)
    private String coverImage;

    /** 图片列表 */
    @Field(type = FieldType.Keyword, index = false)
    private List<String> images;

    /** 卖家ID */
    @Field(type = FieldType.Long)
    private Long sellerId;

    /** 卖家昵称 */
    @Field(type = FieldType.Keyword)
    private String sellerName;

    /** 商品所在地 */
    @Field(type = FieldType.Keyword)
    private String location;

    /** 标签（支持数组搜索） */
    @Field(type = FieldType.Keyword)
    private List<String> tags;

    /** 商品状态 */
    @Field(type = FieldType.Integer)
    private Integer status;

    /** 浏览次数 */
    @Field(type = FieldType.Integer)
    private Integer viewCount;

    /** 收藏次数 */
    @Field(type = FieldType.Integer)
    private Integer likeCount;

    /** 发布时间 */
    @Field(type = FieldType.Date, format = DateFormat.date_hour_minute_second)
    private LocalDateTime createdAt;
}
