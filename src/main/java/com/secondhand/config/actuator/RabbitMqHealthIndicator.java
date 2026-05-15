package com.secondhand.config.actuator;

import com.secondhand.common.constant.MqConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * MQ 队列堆积健康指标
 */
@Component
@RequiredArgsConstructor
public class RabbitMqHealthIndicator implements HealthIndicator {

    private final RabbitAdmin rabbitAdmin;

    @Override
    public Health health() {
        try {
            Health.Builder builder = Health.up();
            for (String queue : new String[]{
                    MqConstants.Queue.ORDER_CANCEL,
                    MqConstants.Queue.ORDER_CANCEL_DLQ,
                    MqConstants.Queue.PRODUCT_ES,
                    MqConstants.Queue.ES_DLQ
            }) {
                java.util.Properties props = rabbitAdmin.getQueueProperties(queue);
                if (props != null) {
                    int msgCount = Integer.parseInt(props.getProperty("QUEUE_MESSAGE_COUNT", "0"));
                    builder.withDetail("queue." + queue + ".messages", msgCount);
                    builder.withDetail("queue." + queue + ".consumers",
                            props.getProperty("QUEUE_CONSUMER_COUNT", "0"));
                }
            }
            return builder.build();
        } catch (Exception e) {
            return Health.down().withDetail("error", e.getMessage()).build();
        }
    }
}
