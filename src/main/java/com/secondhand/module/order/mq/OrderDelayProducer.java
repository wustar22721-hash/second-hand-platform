package com.secondhand.module.order.mq;

import com.secondhand.common.constant.MqConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 订单延迟消息生产者 — 发送 30 分钟 TTL 消息，超时后触发自动取消
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderDelayProducer {

    private final RabbitTemplate rabbitTemplate;

    /** 延迟时间：30 分钟（毫秒） */
    private static final long DELAY_MS = 30 * 60 * 1000L;

    /**
     * 发送订单延迟取消消息
     */
    public void sendDelayMessage(Long orderId) {
        // 消息体：订单ID
        byte[] body = String.valueOf(orderId).getBytes(StandardCharsets.UTF_8);

        MessageProperties props = new MessageProperties();
        props.setExpiration(String.valueOf(DELAY_MS));
        props.setContentType("text/plain");

        Message message = new Message(body, props);

        rabbitTemplate.send(
                MqConstants.Exchange.ORDER_DELAY,
                MqConstants.Key.ORDER_DELAY,
                message
        );

        log.info("订单延迟取消消息已发送: orderId={}, delay={}秒", orderId, DELAY_MS / 1000);
    }
}
