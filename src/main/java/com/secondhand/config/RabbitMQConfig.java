package com.secondhand.config;

import com.secondhand.common.constant.MqConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置 — 订单延迟取消 + ES 异步同步（均带死信队列兜底）
 * 交换机 / 队列 / 路由键常量统一收口到 {@link MqConstants}
 */
@Configuration
public class RabbitMQConfig {

    // ==================== Order Delay（TTL + 死信） ====================

    @Bean
    public TopicExchange orderCancelExchange() {
        return new TopicExchange(MqConstants.Exchange.ORDER_CANCEL, true, false);
    }

    @Bean
    public Queue orderCancelQueue() {
        return QueueBuilder.durable(MqConstants.Queue.ORDER_CANCEL)
                .deadLetterExchange(MqConstants.Exchange.ORDER_CANCEL_DLX)
                .deadLetterRoutingKey(MqConstants.Key.ORDER_CANCEL_DEAD)
                .build();
    }

    @Bean
    public Binding orderCancelBinding() {
        return BindingBuilder.bind(orderCancelQueue()).to(orderCancelExchange()).with(MqConstants.Key.ORDER_CANCEL);
    }

    @Bean
    public TopicExchange orderDelayExchange() {
        return new TopicExchange(MqConstants.Exchange.ORDER_DELAY, true, false);
    }

    @Bean
    public Queue orderDelayQueue() {
        return QueueBuilder.durable(MqConstants.Queue.ORDER_DELAY)
                .deadLetterExchange(MqConstants.Exchange.ORDER_CANCEL)
                .deadLetterRoutingKey(MqConstants.Key.ORDER_CANCEL)
                .build();
    }

    @Bean
    public Binding orderDelayBinding() {
        return BindingBuilder.bind(orderDelayQueue()).to(orderDelayExchange()).with(MqConstants.Key.ORDER_DELAY);
    }

    /** 订单取消死信（消费者异常兜底） */
    @Bean
    public TopicExchange orderCancelDlx() {
        return new TopicExchange(MqConstants.Exchange.ORDER_CANCEL_DLX, true, false);
    }

    @Bean
    public Queue orderCancelDlq() {
        return QueueBuilder.durable(MqConstants.Queue.ORDER_CANCEL_DLQ).build();
    }

    @Bean
    public Binding orderCancelDlqBinding() {
        return BindingBuilder.bind(orderCancelDlq()).to(orderCancelDlx()).with(MqConstants.Key.ORDER_CANCEL_DEAD);
    }

    // ==================== Product ES Sync ====================

    @Bean
    public TopicExchange productEsExchange() {
        return new TopicExchange(MqConstants.Exchange.PRODUCT_ES, true, false);
    }

    @Bean
    public Queue productEsQueue() {
        return QueueBuilder.durable(MqConstants.Queue.PRODUCT_ES)
                .deadLetterExchange(MqConstants.Exchange.ES_DLX)
                .deadLetterRoutingKey(MqConstants.Key.ES_DEAD)
                .build();
    }

    @Bean
    public Binding productEsBinding() {
        return BindingBuilder.bind(productEsQueue()).to(productEsExchange()).with(MqConstants.Key.PRODUCT_ES);
    }

    /** ES 同步死信 */
    @Bean
    public TopicExchange esDlx() {
        return new TopicExchange(MqConstants.Exchange.ES_DLX, true, false);
    }

    @Bean
    public Queue esDlq() {
        return QueueBuilder.durable(MqConstants.Queue.ES_DLQ).build();
    }

    @Bean
    public Binding esDlqBinding() {
        return BindingBuilder.bind(esDlq()).to(esDlx()).with(MqConstants.Key.ES_DEAD);
    }

    // ==================== 消息转换器 + 重试 ====================

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    public static int getRetryCount(org.springframework.amqp.core.Message message) {
        try {
            return message.getMessageProperties().getHeader("x-retry-count") != null
                    ? (int) message.getMessageProperties().getHeader("x-retry-count")
                    : 0;
        } catch (Exception e) {
            return 0;
        }
    }
}
