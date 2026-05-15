package com.secondhand.module.message.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 会话视图
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "会话视图")
public class ConversationVO {

    @Schema(description = "会话ID")
    private Long conversationId;

    @Schema(description = "对方用户信息")
    private TargetUserVO targetUser;

    @Schema(description = "商品信息")
    private ProductBriefVO productInfo;

    @Schema(description = "最后一条消息")
    private String lastMessage;

    @Schema(description = "最后消息时间")
    private LocalDateTime lastMessageTime;

    @Schema(description = "未读消息数")
    private Integer unreadCount;
}
