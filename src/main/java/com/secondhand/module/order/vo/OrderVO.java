package com.secondhand.module.order.vo;

import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.vo.UserVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单视图（含买家、卖家、商品信息）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "订单视图")
public class OrderVO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "订单号")
    private String orderNo;

    @Schema(description = "商品ID")
    private Long productId;

    @Schema(description = "商品标题")
    private String productTitle;

    @Schema(description = "商品封面图")
    private String productImage;

    @Schema(description = "实付金额")
    private BigDecimal amount;

    @Schema(description = "订单状态：0待支付 1已支付 2已发货 3已完成 4已取消 5已退款")
    private Integer status;

    @Schema(description = "状态文本")
    private String statusDesc;

    @Schema(description = "买家备注")
    private String remark;

    @Schema(description = "支付时间")
    private LocalDateTime payTime;

    @Schema(description = "取消时间")
    private LocalDateTime cancelTime;

    @Schema(description = "完成时间")
    private LocalDateTime finishTime;

    @Schema(description = "买家信息")
    private UserVO buyer;

    @Schema(description = "卖家信息")
    private UserVO seller;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
