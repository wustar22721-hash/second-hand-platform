package com.secondhand.module.order.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.order.dto.CreateOrderDTO;
import com.secondhand.module.order.dto.OrderQueryDTO;
import com.secondhand.module.order.service.OrderService;
import com.secondhand.module.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 订单控制器 — 下单、支付、发货、确认收货、取消
 */
@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
@Tag(name = "订单接口", description = "订单创建、支付、发货、确认收货、取消")
public class OrderController {

    private final OrderService orderService;

    /**
     * 创建订单（买家下单）
     */
    @PostMapping
    @Operation(summary = "创建订单", description = "买家下单购买商品，商品将锁定为交易中，30分钟未支付自动取消")
    public Result<OrderVO> create(@Valid @RequestBody CreateOrderDTO dto) {
        OrderVO vo = orderService.createOrder(dto);
        return Result.ok(vo);
    }

    /**
     * 支付订单（模拟）
     */
    @PostMapping("/{id}/pay")
    @Operation(summary = "支付订单", description = "模拟支付，将订单状态改为已支付")
    public Result<Void> pay(@Parameter(description = "订单ID") @PathVariable Long id) {
        orderService.payOrder(id);
        return Result.ok();
    }

    /**
     * 卖家发货
     */
    @PostMapping("/{id}/ship")
    @Operation(summary = "卖家发货", description = "将订单状态改为已发货，仅卖家可操作")
    public Result<Void> ship(@Parameter(description = "订单ID") @PathVariable Long id) {
        orderService.shipOrder(id);
        return Result.ok();
    }

    /**
     * 确认收货
     */
    @PostMapping("/{id}/confirm")
    @Operation(summary = "确认收货", description = "买家确认收货，订单完成，商品标记为已售出")
    public Result<Void> confirm(@Parameter(description = "订单ID") @PathVariable Long id) {
        orderService.confirmReceipt(id);
        return Result.ok();
    }

    /**
     * 取消订单（买家手动取消）
     */
    @PostMapping("/{id}/cancel")
    @Operation(summary = "取消订单", description = "取消待支付的订单，商品恢复为在售")
    public Result<Void> cancel(@Parameter(description = "订单ID") @PathVariable Long id) {
        orderService.cancelOrder(id);
        return Result.ok();
    }

    /**
     * 订单详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "订单详情", description = "查看订单完整信息（含买家、卖家），仅买卖双方可查看")
    public Result<OrderVO> detail(@Parameter(description = "订单ID") @PathVariable Long id) {
        OrderVO vo = orderService.getOrderDetail(id);
        return Result.ok(vo);
    }

    /**
     * 我买的订单
     */
    @GetMapping("/buy/list")
    @Operation(summary = "我买的订单", description = "查看我作为买家的订单列表，可按状态筛选")
    public Result<PageResult<OrderVO>> buyList(@Valid OrderQueryDTO query) {
        PageResult<OrderVO> page = orderService.getMyBuyOrders(query);
        return Result.ok(page);
    }

    /**
     * 我卖的订单
     */
    @GetMapping("/sell/list")
    @Operation(summary = "我卖的订单", description = "查看我作为卖家的订单列表，可按状态筛选")
    public Result<PageResult<OrderVO>> sellList(@Valid OrderQueryDTO query) {
        PageResult<OrderVO> page = orderService.getMySellOrders(query);
        return Result.ok(page);
    }
}
