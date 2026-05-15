package com.secondhand.module.product.es;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.secondhand.common.constant.MqConstants;
import com.secondhand.config.RabbitMQConfig;
import com.secondhand.module.product.service.ProductSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * ES 同步消息消费者 — 最多重试 3 次，超出进入死信队列
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEsConsumer {

    private final ProductSearchService productSearchService;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MqConstants.Queue.PRODUCT_ES)
    public void handleSyncMessage(Message message, Channel channel,
                                   @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        try {
            EsSyncMessage syncMessage = objectMapper.readValue(message.getBody(), EsSyncMessage.class);
            log.info("收到 ES 同步消息: productId={}, type={}", syncMessage.getProductId(), syncMessage.getType());

            switch (syncMessage.getType()) {
                case CREATE:
                case UPDATE:
                    productSearchService.saveProductDocument(syncMessage.getProductId());
                    break;
                case DELETE:
                    productSearchService.deleteProductDocument(syncMessage.getProductId());
                    break;
                default:
                    log.warn("未知的同步类型: {}", syncMessage.getType());
            }

            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("ES 同步消息处理失败 (retry={}): {}",
                    RabbitMQConfig.getRetryCount(message), e.getMessage(), e);
            rejectWithRetryLimit(message, channel, deliveryTag);
        }
    }

    private void rejectWithRetryLimit(Message message, Channel channel, long deliveryTag) {
        try {
            int retry = RabbitMQConfig.getRetryCount(message) + 1;
            if (retry >= MqConstants.MAX_CONSUMER_RETRY) {
                log.error("ES 同步消息已达最大重试次数({}), 进入死信队列", retry);
                channel.basicReject(deliveryTag, false);
            } else {
                message.getMessageProperties().setHeader("x-retry-count", retry);
                channel.basicNack(deliveryTag, false, true);
            }
        } catch (IOException ex) {
            log.error("消息拒绝失败", ex);
        }
    }
}
