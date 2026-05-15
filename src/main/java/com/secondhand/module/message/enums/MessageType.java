package com.secondhand.module.message.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息类型枚举
 */
@Getter
@AllArgsConstructor
public enum MessageType {

    /** 文字消息 */
    TEXT("TEXT"),
    /** 图片消息 */
    IMAGE("IMAGE"),
    /** 系统消息 */
    SYSTEM("SYSTEM");

    private final String value;
}
