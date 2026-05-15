package com.secondhand.module.product.es;

import com.secondhand.common.constant.MqConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * ES 同步消息生产者 — 商品变更后异步通知 ES 同步
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEsProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发送 ES 同步消息
     */
    public void sendSyncMessage(Long productId, EsSyncType type) {
        EsSyncMessage message = EsSyncMessage.builder()
                .type(type)
                .productId(productId)
                .build();
        rabbitTemplate.convertAndSend(
                MqConstants.Exchange.PRODUCT_ES,
                MqConstants.Key.PRODUCT_ES,
                message
        );
        log.info("ES 同步消息已发送: productId={}, type={}", productId, type);
    }
}
