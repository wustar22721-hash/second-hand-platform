package com.secondhand.module.product.es;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * ES 同步消息（通过 RabbitMQ 传递）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EsSyncMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 操作类型 */
    private EsSyncType type;

    /** 商品ID */
    private Long productId;
}
