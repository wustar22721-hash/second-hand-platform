package com.secondhand.module.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 商品分类实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_category")
public class Category {

    /** 分类ID */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /** 父分类ID，0为顶级分类 */
    private Integer parentId;

    /** 分类名称 */
    private String name;

    /** 分类图标 */
    private String icon;

    /** 排序值 */
    private Integer sort;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
