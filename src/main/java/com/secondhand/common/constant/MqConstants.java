package com.secondhand.common.constant;

/**
 * RabbitMQ 常量（交换机 / 队列 / 路由键 / 重试配置）
 *
 * <pre>
 * 使用方式：MqConstants.Exchange.xxx  /  MqConstants.Queue.xxx  /  MqConstants.Key.xxx
 * </pre>
 */
public final class MqConstants {

    private MqConstants() {}

    /** 最大消费重试次数 */
    public static final int MAX_CONSUMER_RETRY = 3;

    // ==================== 交换机 ====================
    public static final class Exchange {
        public static final String ORDER_DELAY = "order.delay.exchange";
        public static final String ORDER_CANCEL = "order.cancel.exchange";
        public static final String ORDER_CANCEL_DLX = "order.cancel.dlx";
        public static final String PRODUCT_ES = "product.es.exchange";
        public static final String ES_DLX = "product.es.dlx";

        private Exchange() {}
    }

    // ==================== 队列 ====================
    public static final class Queue {
        public static final String ORDER_DELAY = "order.delay.queue";
        public static final String ORDER_CANCEL = "order.cancel.queue";
        public static final String ORDER_CANCEL_DLQ = "order.cancel.dlq";
        public static final String PRODUCT_ES = "product.es.queue";
        public static final String ES_DLQ = "product.es.dlq";

        private Queue() {}
    }

    // ==================== 路由键 ====================
    public static final class Key {
        public static final String ORDER_DELAY = "order.delay";
        public static final String ORDER_CANCEL = "order.cancel";
        public static final String ORDER_CANCEL_DEAD = "order.cancel.dead";
        public static final String PRODUCT_ES = "product.es.sync";
        public static final String ES_DEAD = "product.es.dead";

        private Key() {}
    }
}
