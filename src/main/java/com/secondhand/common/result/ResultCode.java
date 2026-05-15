package com.secondhand.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用响应状态码
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    // ==================== 通用状态码 ====================
    SUCCESS(200, "请求成功"),
    FAIL(500, "请求失败"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或Token已失效"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // ==================== 业务状态码 ====================
    // 商品相关 1xxxx
    PRODUCT_SOLD_OUT(10001, "商品已售出"),
    PRODUCT_OUT_OF_STOCK(10002, "库存不足"),
    PRODUCT_NOT_FOUND(10003, "商品不存在"),
    PRODUCT_OFF_SHELF(10004, "商品已下架"),

    // 订单相关 2xxxx
    ORDER_STATUS_ERROR(20001, "订单状态异常"),
    ORDER_NOT_FOUND(20002, "订单不存在"),
    ORDER_CANNOT_CANCEL(20003, "订单无法取消"),
    ORDER_ALREADY_PAID(20004, "订单已支付"),

    // 用户相关 3xxxx
    USER_NOT_FOUND(30001, "用户不存在"),
    USER_PASSWORD_ERROR(30002, "密码错误"),
    USER_ACCOUNT_DISABLED(30003, "账号已被禁用"),
    USER_ALREADY_EXISTS(30004, "用户名已存在"),
    TOKEN_INVALID(30005, "Token无效"),
    TOKEN_EXPIRED(30006, "Token已过期"),
    REFRESH_TOKEN_INVALID(30007, "Refresh Token无效或已过期"),
    PASSWORD_NOT_MATCH(30008, "两次密码不一致"),

    // 文件相关 4xxxx
    FILE_UPLOAD_FAILED(40001, "文件上传失败"),
    FILE_FORMAT_INVALID(40002, "文件格式不支持"),
    FILE_SIZE_EXCEEDED(40003, "文件大小超出限制");

    /** 状态码 */
    private final Integer code;

    /** 状态消息 */
    private final String message;
}
