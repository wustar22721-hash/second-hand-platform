package com.secondhand.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商品状态枚举
 */
@Getter
@AllArgsConstructor
public enum ProductStatus {

    /** 待审核 */
    PENDING(0, "待审核"),
    /** 在售 */
    ON_SALE(1, "在售"),
    /** 已售出 */
    SOLD(2, "已售出"),
    /** 已下架 */
    OFF_SHELF(3, "已下架"),
    /** 交易中（有人下单但未付款） */
    TRADING(4, "交易中");

    private final Integer code;
    private final String desc;
}
