package com.secondhand.module.order.mq;

import com.rabbitmq.client.Channel;
import com.secondhand.common.enums.OrderStatus;
import com.secondhand.common.constant.MqConstants;
import com.secondhand.config.RabbitMQConfig;
import com.secondhand.module.order.entity.Order;
import com.secondhand.module.order.mapper.OrderMapper;
import com.secondhand.module.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 订单延迟取消消费者 — 超时后自动取消未支付订单（最多重试 3 次，超出进入死信队列）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderDelayConsumer {

    private final OrderMapper orderMapper;
    private final OrderService orderService;

    @RabbitListener(queues = MqConstants.Queue.ORDER_CANCEL)
    public void handleDelayCancel(Message message, Channel channel,
                                   @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            Long orderId = Long.parseLong(new String(message.getBody()));

            log.info("收到订单超时取消消息: orderId={}", orderId);

            Order order = orderMapper.selectById(orderId);
            if (order != null && order.getStatus() == OrderStatus.PENDING.getCode()) {
                orderService.cancelOrderInternal(orderId);
                log.info("订单超时自动取消成功: orderId={}", orderId);
            } else {
                log.info("订单无需取消: orderId={}, currentStatus={}",
                        orderId, order != null ? order.getStatus() : "null");
            }

            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("订单超时取消处理失败 (retry={}): {}",
                    RabbitMQConfig.getRetryCount(message), e.getMessage(), e);
            rejectWithRetryLimit(message, channel, deliveryTag);
        }
    }

    /**
     * 有限重试：超过 MAX_RETRY 次则进入死信队列，否则重新入队
     */
    private void rejectWithRetryLimit(Message message, Channel channel, long deliveryTag) {
        try {
            int retry = RabbitMQConfig.getRetryCount(message) + 1;
            if (retry >= MqConstants.MAX_CONSUMER_RETRY) {
                log.error("订单取消消息已达最大重试次数({}), 进入死信队列", retry);
                channel.basicReject(deliveryTag, false); // 不 requeue → DLQ
            } else {
                message.getMessageProperties().setHeader("x-retry-count", retry);
                channel.basicNack(deliveryTag, false, true); // requeue
            }
        } catch (IOException ex) {
            log.error("消息拒绝失败", ex);
        }
    }
}
