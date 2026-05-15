package com.secondhand.module.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单查询参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "订单查询参数")
public class OrderQueryDTO {

    @Schema(description = "订单状态：0待支付 1已支付 2已发货 3已完成 4已取消 5已退款")
    private Integer status;

    @Schema(description = "页码，默认1", example = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页大小，默认10", example = "10")
    private Integer pageSize = 10;
}
