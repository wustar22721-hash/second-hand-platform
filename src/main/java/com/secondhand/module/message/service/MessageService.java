package com.secondhand.module.message.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.message.dto.SendMessageDTO;
import com.secondhand.module.message.vo.ConversationVO;
import com.secondhand.module.message.vo.MessageVO;

import java.util.List;

/**
 * 消息服务接口
 */
public interface MessageService {

    /**
     * 发送消息
     */
    MessageVO sendMessage(SendMessageDTO dto);

    /**
     * 获取会话列表
     */
    List<ConversationVO> getConversationList();

    /**
     * 获取聊天记录（分页）
     */
    PageResult<MessageVO> getMessageHistory(Long conversationId, Integer pageNum, Integer pageSize);

    /**
     * 标记会话已读
     */
    void markAsRead(Long conversationId);

    /**
     * 获取未读消息总数
     */
    Long getUnreadCount();

    /**
     * 判断用户是否在线
     */
    boolean isUserOnline(Long userId);
}
