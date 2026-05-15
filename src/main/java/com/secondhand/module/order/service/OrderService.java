package com.secondhand.module.order.service;

import com.secondhand.common.result.PageResult;
import com.secondhand.module.order.dto.CreateOrderDTO;
import com.secondhand.module.order.dto.OrderQueryDTO;
import com.secondhand.module.order.vo.OrderVO;

/**
 * 订单服务接口
 */
public interface OrderService {

    /**
     * 创建订单（买家下单）
     */
    OrderVO createOrder(CreateOrderDTO dto);

    /**
     * 取消订单（买家手动取消，校验买家身份）
     */
    void cancelOrder(Long orderId);

    /**
     * 取消订单（内部调用 — MQ超时自动取消，不校验身份）
     */
    void cancelOrderInternal(Long orderId);

    /**
     * 模拟支付
     */
    void payOrder(Long orderId);

    /**
     * 卖家发货
     */
    void shipOrder(Long orderId);

    /**
     * 买家确认收货
     */
    void confirmReceipt(Long orderId);

    /**
     * 订单详情
     */
    OrderVO getOrderDetail(Long orderId);

    /**
     * 我买的订单
     */
    PageResult<OrderVO> getMyBuyOrders(OrderQueryDTO query);

    /**
     * 我卖的订单
     */
    PageResult<OrderVO> getMySellOrders(OrderQueryDTO query);
}
