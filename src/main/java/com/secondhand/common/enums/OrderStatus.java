package com.secondhand.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态枚举
 */
@Getter
@AllArgsConstructor
public enum OrderStatus {

    /** 待支付 */
    PENDING(0, "待支付"),
    /** 已支付 */
    PAID(1, "已支付"),
    /** 已发货 */
    SHIPPED(2, "已发货"),
    /** 已完成 */
    COMPLETED(3, "已完成"),
    /** 已取消 */
    CANCELLED(4, "已取消"),
    /** 已退款 */
    REFUNDED(5, "已退款");

    private final Integer code;
    private final String desc;

    public static String getDescByCode(Integer code) {
        for (OrderStatus status : values()) {
            if (status.getCode().equals(code)) {
                return status.getDesc();
            }
        }
        return "未知状态";
    }
}
