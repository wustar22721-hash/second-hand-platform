package com.secondhand.module.message.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发送消息请求参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "发送消息请求")
public class SendMessageDTO {

    @NotNull(message = "接收者ID不能为空")
    @Schema(description = "接收者ID（卖家或买家）", example = "2")
    private Long receiverId;

    @NotNull(message = "商品ID不能为空")
    @Schema(description = "关联商品ID", example = "1")
    private Long productId;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 1000, message = "消息内容最长1000字符")
    @Schema(description = "消息内容", example = "这个还能便宜吗？")
    private String content;

    @Schema(description = "消息类型：TEXT/IMAGE/SYSTEM", example = "TEXT")
    private String messageType = "TEXT";
}
