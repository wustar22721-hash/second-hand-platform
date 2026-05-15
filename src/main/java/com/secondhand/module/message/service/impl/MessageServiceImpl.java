package com.secondhand.module.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.message.dto.SendMessageDTO;
import com.secondhand.module.message.entity.Conversation;
import com.secondhand.module.message.entity.Message;
import com.secondhand.module.message.enums.MessageType;
import com.secondhand.module.message.mapper.ConversationMapper;
import com.secondhand.module.message.mapper.MessageMapper;
import com.secondhand.module.message.service.MessageService;
import com.secondhand.module.message.vo.*;
import com.secondhand.module.message.websocket.ChatWebSocketHandler;
import com.secondhand.module.message.websocket.WebSocketSessionManager;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final ConversationMapper conversationMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final ChatWebSocketHandler chatWebSocketHandler;
    private final WebSocketSessionManager sessionManager;
    private final ObjectMapper objectMapper;

    // ==================== 发送消息 ====================

    @Override
    @Transactional
    public MessageVO sendMessage(SendMessageDTO dto) {
        Long senderId = getCurrentUserId();

        // 1. 查找或创建会话
        Conversation conversation = findOrCreateConversation(senderId, dto.getReceiverId(), dto.getProductId());

        // 2. 保存消息
        String messageType = dto.getMessageType() != null ? dto.getMessageType() : MessageType.TEXT.getValue();
        Message message = Message.builder()
                .conversationId(conversation.getId())
                .senderId(senderId)
                .receiverId(dto.getReceiverId())
                .productId(dto.getProductId())
                .content(dto.getContent())
                .messageType(messageType)
                .isRead(0)
                .build();
        messageMapper.insert(message);

        // 3. 更新会话
        conversation.setLastMessage(dto.getContent());
        conversation.setLastMessageTime(LocalDateTime.now());
        // 增加接收者的未读数
        if (senderId.equals(conversation.getBuyerId())) {
            conversation.setSellerUnreadCount(conversation.getSellerUnreadCount() + 1);
        } else {
            conversation.setBuyerUnreadCount(conversation.getBuyerUnreadCount() + 1);
        }
        conversationMapper.updateById(conversation);

        // 4. 构建 VO
        User sender = userMapper.selectById(senderId);
        MessageVO vo = MessageVO.builder()
                .id(message.getId())
                .senderId(senderId)
                .receiverId(dto.getReceiverId())
                .senderName(sender != null ? sender.getNickname() : "")
                .senderAvatar(sender != null ? sender.getAvatar() : "")
                .content(dto.getContent())
                .messageType(messageType)
                .isRead(0)
                .createdAt(message.getCreatedAt())
                .build();

        // 5. WebSocket 实时推送给接收者
        try {
            Map<String, Object> pushData = new LinkedHashMap<>();
            pushData.put("type", "CHAT");
            pushData.put("data", vo);
            String json = objectMapper.writeValueAsString(pushData);
            chatWebSocketHandler.pushMessage(dto.getReceiverId(), json);
        } catch (Exception e) {
            log.error("WebSocket 推送失败: {}", e.getMessage());
        }

        log.info("消息发送成功: conversationId={}, senderId={}, receiverId={}", conversation.getId(), senderId, dto.getReceiverId());
        return vo;
    }

    // ==================== 会话列表 ====================

    @Override
    public List<ConversationVO> getConversationList() {
        Long userId = getCurrentUserId();

        // 查询当前用户作为买家或卖家的所有会话
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(Conversation::getBuyerId, userId)
                        .or().eq(Conversation::getSellerId, userId))
                .orderByDesc(Conversation::getLastMessageTime);

        List<Conversation> conversations = conversationMapper.selectList(wrapper);

        return conversations.stream()
                .map(conv -> buildConversationVO(conv, userId))
                .collect(Collectors.toList());
    }

    // ==================== 聊天记录 ====================

    @Override
    public PageResult<MessageVO> getMessageHistory(Long conversationId, Integer pageNum, Integer pageSize) {
        Long userId = getCurrentUserId();

        // 校验会话权限
        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (!conversation.getBuyerId().equals(userId) && !conversation.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        // 分页查询消息（按时间正序）
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getConversationId, conversationId)
                .orderByDesc(Message::getCreatedAt);

        Page<Message> page = new Page<>(pageNum, pageSize);
        Page<Message> resultPage = messageMapper.selectPage(page, wrapper);

        // 批量查询发送者信息
        Set<Long> senderIds = resultPage.getRecords().stream()
                .map(Message::getSenderId)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = new HashMap<>();
        if (!senderIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(senderIds);
            for (User user : users) {
                userMap.put(user.getId(), user);
            }
        }

        List<MessageVO> voList = resultPage.getRecords().stream()
                .sorted(Comparator.comparing(Message::getCreatedAt)) // 正序
                .map(msg -> {
                    User sender = userMap.get(msg.getSenderId());
                    return MessageVO.builder()
                            .id(msg.getId())
                            .senderId(msg.getSenderId())
                            .receiverId(msg.getReceiverId())
                            .senderName(sender != null ? sender.getNickname() : "")
                            .senderAvatar(sender != null ? sender.getAvatar() : "")
                            .content(msg.getContent())
                            .messageType(msg.getMessageType())
                            .isRead(msg.getIsRead())
                            .createdAt(msg.getCreatedAt())
                            .build();
                })
                .collect(Collectors.toList());

        return PageResult.<MessageVO>builder()
                .records(voList)
                .total(resultPage.getTotal())
                .size(resultPage.getSize())
                .current(resultPage.getCurrent())
                .pages(resultPage.getPages())
                .build();
    }

    // ==================== 标记已读 ====================

    @Override
    @Transactional
    public void markAsRead(Long conversationId) {
        Long userId = getCurrentUserId();

        Conversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            return;
        }

        // 将对方的未读消息标记为已读
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getConversationId, conversationId)
                .eq(Message::getReceiverId, userId)
                .eq(Message::getIsRead, 0);

        List<Message> unreadMessages = messageMapper.selectList(wrapper);
        for (Message msg : unreadMessages) {
            msg.setIsRead(1);
            messageMapper.updateById(msg);
        }

        // 清零当前用户侧的未读数
        if (userId.equals(conversation.getBuyerId())) {
            conversation.setBuyerUnreadCount(0);
        } else {
            conversation.setSellerUnreadCount(0);
        }
        conversationMapper.updateById(conversation);

        log.info("会话已标记为已读: conversationId={}, userId={}", conversationId, userId);
    }

    // ==================== 未读总数 ====================

    @Override
    public Long getUnreadCount() {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(Conversation::getBuyerId, userId)
                        .or().eq(Conversation::getSellerId, userId));

        List<Conversation> conversations = conversationMapper.selectList(wrapper);

        long total = 0;
        for (Conversation conv : conversations) {
            if (userId.equals(conv.getBuyerId())) {
                total += conv.getBuyerUnreadCount();
            } else {
                total += conv.getSellerUnreadCount();
            }
        }
        return total;
    }

    // ==================== 在线状态 ====================

    @Override
    public boolean isUserOnline(Long userId) {
        return sessionManager.isOnline(userId);
    }

    // ==================== 内部工具方法 ====================

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getDetails() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        Object details = authentication.getDetails();
        if (details instanceof Long) {
            return (Long) details;
        }
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, authentication.getName())
        );
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user.getId();
    }

    /**
     * 查找或创建会话（buyer + seller + product 唯一）
     */
    private Conversation findOrCreateConversation(Long senderId, Long receiverId, Long productId) {
        // 从商品表获取卖家ID来判断角色
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        Long buyerId, sellerId;
        if (senderId.equals(product.getSellerId())) {
            // 发送者是卖家，则对方是买家
            sellerId = senderId;
            buyerId = receiverId;
        } else {
            // 发送者是买家（或陌生人），对方是卖家
            buyerId = senderId;
            sellerId = receiverId;
        }

        // 查找已有会话
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getBuyerId, buyerId)
                .eq(Conversation::getSellerId, sellerId)
                .eq(Conversation::getProductId, productId);

        Conversation conversation = conversationMapper.selectOne(wrapper);
        if (conversation != null) {
            return conversation;
        }

        // 创建新会话
        conversation = Conversation.builder()
                .buyerId(buyerId)
                .sellerId(sellerId)
                .productId(productId)
                .lastMessage("")
                .lastMessageTime(LocalDateTime.now())
                .buyerUnreadCount(0)
                .sellerUnreadCount(0)
                .build();
        conversationMapper.insert(conversation);

        log.info("创建新会话: conversationId={}, buyerId={}, sellerId={}, productId={}",
                conversation.getId(), buyerId, sellerId, productId);
        return conversation;
    }

    /**
     * 构建 ConversationVO
     */
    private ConversationVO buildConversationVO(Conversation conv, Long currentUserId) {
        // 确定对方：如果我是买家，对方是卖家
        boolean isBuyer = currentUserId.equals(conv.getBuyerId());
        Long targetUserId = isBuyer ? conv.getSellerId() : conv.getBuyerId();
        int unreadCount = isBuyer ? conv.getBuyerUnreadCount() : conv.getSellerUnreadCount();

        // 查询对方信息
        User targetUser = userMapper.selectById(targetUserId);
        TargetUserVO targetVO = TargetUserVO.builder()
                .id(targetUser != null ? targetUser.getId() : targetUserId)
                .username(targetUser != null ? targetUser.getUsername() : "")
                .nickname(targetUser != null ? targetUser.getNickname() : "")
                .avatar(targetUser != null ? targetUser.getAvatar() : "")
                .build();

        // 查询商品信息
        Product product = productMapper.selectById(conv.getProductId());
        ProductBriefVO productVO = ProductBriefVO.builder()
                .id(product != null ? product.getId() : null)
                .title(product != null ? product.getTitle() : "")
                .price(product != null ? product.getPrice() : null)
                .coverImage(product != null ? product.getCoverImage() : "")
                .build();

        return ConversationVO.builder()
                .conversationId(conv.getId())
                .targetUser(targetVO)
                .productInfo(productVO)
                .lastMessage(conv.getLastMessage())
                .lastMessageTime(conv.getLastMessageTime())
                .unreadCount(unreadCount)
                .build();
    }
}
