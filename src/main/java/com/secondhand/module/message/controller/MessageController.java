package com.secondhand.module.message.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.message.dto.SendMessageDTO;
import com.secondhand.module.message.service.MessageService;
import com.secondhand.module.message.vo.ConversationVO;
import com.secondhand.module.message.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息控制器 — 发送消息、会话管理、在线状态
 */
@Slf4j
@RestController
@RequestMapping("/api/message")
@RequiredArgsConstructor
@Tag(name = "消息接口", description = "即时消息发送、会话管理、在线状态")
public class MessageController {

    private final MessageService messageService;

    /**
     * 发送消息
     */
    @PostMapping("/send")
    @Operation(summary = "发送消息", description = "发送一条聊天消息，自动创建会话并 WebSocket 实时推送给接收者")
    public Result<MessageVO> send(@Valid @RequestBody SendMessageDTO dto) {
        MessageVO vo = messageService.sendMessage(dto);
        return Result.ok(vo);
    }

    /**
     * 会话列表
     */
    @GetMapping("/conversations")
    @Operation(summary = "会话列表", description = "获取当前用户的所有会话，按最后消息时间降序")
    public Result<List<ConversationVO>> conversations() {
        List<ConversationVO> list = messageService.getConversationList();
        return Result.ok(list);
    }

    /**
     * 聊天记录
     */
    @GetMapping("/history/{conversationId}")
    @Operation(summary = "聊天记录", description = "分页获取指定会话的聊天记录，仅会话参与者可查看")
    public Result<PageResult<MessageVO>> history(
            @Parameter(description = "会话ID") @PathVariable Long conversationId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "20") Integer pageSize) {
        PageResult<MessageVO> page = messageService.getMessageHistory(conversationId, pageNum, pageSize);
        return Result.ok(page);
    }

    /**
     * 标记已读
     */
    @PostMapping("/read/{conversationId}")
    @Operation(summary = "标记已读", description = "将指定会话中发给当前用户的未读消息标记为已读")
    public Result<Void> markAsRead(
            @Parameter(description = "会话ID") @PathVariable Long conversationId) {
        messageService.markAsRead(conversationId);
        return Result.ok();
    }

    /**
     * 未读总数
     */
    @GetMapping("/unread/count")
    @Operation(summary = "未读消息总数", description = "获取当前用户所有会话的未读消息总数")
    public Result<Long> unreadCount() {
        Long count = messageService.getUnreadCount();
        return Result.ok(count);
    }

    /**
     * 查询用户在线状态
     */
    @GetMapping("/online/{userId}")
    @Operation(summary = "查询在线状态", description = "通过 Redis 查询指定用户是否在线")
    public Result<Boolean> isOnline(
            @Parameter(description = "用户ID") @PathVariable Long userId) {
        boolean online = messageService.isUserOnline(userId);
        return Result.ok(online);
    }
}
