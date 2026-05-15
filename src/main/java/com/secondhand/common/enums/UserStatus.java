package com.secondhand.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态枚举
 */
@Getter
@AllArgsConstructor
public enum UserStatus {

    /** 正常 */
    NORMAL(1, "正常"),
    /** 禁用 */
    DISABLED(0, "禁用");

    private final Integer code;
    private final String desc;
}
