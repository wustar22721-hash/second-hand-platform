package com.secondhand.module.message.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 会话实体（唯一标识：buyerId + sellerId + productId）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_conversation")
public class Conversation {

    /** 会话ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 买家ID */
    private Long buyerId;

    /** 卖家ID */
    private Long sellerId;

    /** 关联商品ID */
    private Long productId;

    /** 最后一条消息内容 */
    private String lastMessage;

    /** 最后一条消息时间 */
    private LocalDateTime lastMessageTime;

    /** 买家未读数 */
    private Integer buyerUnreadCount;

    /** 卖家未读数 */
    private Integer sellerUnreadCount;

    /** 创建时间（自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（自动填充） */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /** 逻辑删除 */
    @TableLogic
    private Integer deleted;
}
