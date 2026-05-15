package com.secondhand.module.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.secondhand.common.enums.OrderStatus;
import com.secondhand.common.enums.ProductStatus;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.order.dto.CreateOrderDTO;
import com.secondhand.module.order.dto.OrderQueryDTO;
import com.secondhand.module.order.entity.Order;
import com.secondhand.module.order.mapper.OrderMapper;
import com.secondhand.module.order.mq.OrderDelayProducer;
import com.secondhand.module.order.service.OrderService;
import com.secondhand.module.order.vo.OrderVO;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import com.secondhand.module.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final OrderDelayProducer orderDelayProducer;

    // ==================== 创建订单 ====================

    @Override
    @Transactional
    public OrderVO createOrder(CreateOrderDTO dto) {
        Long buyerId = getCurrentUserId();

        // 1. 查询商品
        Product product = productMapper.selectById(dto.getProductId());
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        // 2. 商品必须在售
        if (product.getStatus() != ProductStatus.ON_SALE.getCode()) {
            throw new BusinessException(ResultCode.PRODUCT_SOLD_OUT);
        }

        // 3. 不能购买自己的商品
        if (product.getSellerId().equals(buyerId)) {
            throw new BusinessException(400, "不能购买自己的商品");
        }

        // 4. 生成订单号（时间戳 + UUID 前8位）
        String orderNo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();

        // 5. 创建订单
        Order order = Order.builder()
                .orderNo(orderNo)
                .buyerId(buyerId)
                .sellerId(product.getSellerId())
                .productId(product.getId())
                .productTitle(product.getTitle())
                .productImage(product.getCoverImage())
                .amount(product.getPrice())
                .status(OrderStatus.PENDING.getCode())
                .remark(dto.getRemark())
                .build();

        orderMapper.insert(order);

        // 6. 锁定商品 → 交易中
        product.setStatus(ProductStatus.TRADING.getCode());
        productMapper.updateById(product);

        // 7. 发送 30 分钟延迟取消消息
        orderDelayProducer.sendDelayMessage(order.getId());

        log.info("订单创建成功: orderId={}, orderNo={}, buyerId={}, productId={}", order.getId(), orderNo, buyerId, product.getId());

        return buildOrderVO(order);
    }

    // ==================== 取消订单 ====================

    @Override
    @Transactional
    public void cancelOrder(Long orderId) {
        Order order = getOwnOrderAsBuyer(orderId);

        // 只有待支付状态才能取消
        if (order.getStatus() != OrderStatus.PENDING.getCode()) {
            throw new BusinessException(ResultCode.ORDER_CANNOT_CANCEL);
        }

        cancelOrderInternal(order.getId());
        log.info("订单已取消: orderId={}", orderId);
    }

    /**
     * 内部取消（MQ 超时自动取消，不校验身份）
     */
    @Override
    @Transactional
    public void cancelOrderInternal(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (order.getStatus() != OrderStatus.PENDING.getCode()) {
            return; // 已支付/已取消，幂等跳过
        }
        doCancel(order);
    }

    // ==================== 模拟支付 ====================

    @Override
    @Transactional
    public void payOrder(Long orderId) {
        Order order = getOwnOrderAsBuyer(orderId);

        if (order.getStatus() != OrderStatus.PENDING.getCode()) {
            throw new BusinessException(20001, "订单状态异常，无法支付");
        }

        order.setStatus(OrderStatus.PAID.getCode());
        order.setPayTime(LocalDateTime.now());
        orderMapper.updateById(order);
        log.info("订单支付成功: orderId={}", orderId);
    }

    // ==================== 卖家发货 ====================

    @Override
    @Transactional
    public void shipOrder(Long orderId) {
        Order order = getOwnOrderAsSeller(orderId);

        if (order.getStatus() != OrderStatus.PAID.getCode()) {
            throw new BusinessException(20001, "订单状态异常，无法发货");
        }

        order.setStatus(OrderStatus.SHIPPED.getCode());
        orderMapper.updateById(order);
        log.info("订单已发货: orderId={}", orderId);
    }

    // ==================== 确认收货 ====================

    @Override
    @Transactional
    public void confirmReceipt(Long orderId) {
        Order order = getOwnOrderAsBuyer(orderId);

        if (order.getStatus() != OrderStatus.SHIPPED.getCode()) {
            throw new BusinessException(20001, "订单状态异常，无法确认收货");
        }

        order.setStatus(OrderStatus.COMPLETED.getCode());
        order.setFinishTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 商品标记为已售出
        Product product = productMapper.selectById(order.getProductId());
        if (product != null) {
            product.setStatus(ProductStatus.SOLD.getCode());
            productMapper.updateById(product);
        }

        log.info("订单已完成: orderId={}", orderId);
    }

    // ==================== 订单详情 ====================

    @Override
    public OrderVO getOrderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }

        // 权限校验：买家或卖家才能查看
        Long userId = getCurrentUserId();
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        return buildOrderVO(order);
    }

    // ==================== 我买的 ====================

    @Override
    public PageResult<OrderVO> getMyBuyOrders(OrderQueryDTO query) {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getBuyerId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(Order::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Order::getCreatedAt);

        return queryPage(query, wrapper);
    }

    // ==================== 我卖的 ====================

    @Override
    public PageResult<OrderVO> getMySellOrders(OrderQueryDTO query) {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getSellerId, userId);
        if (query.getStatus() != null) {
            wrapper.eq(Order::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Order::getCreatedAt);

        return queryPage(query, wrapper);
    }

    // ==================== 内部工具方法 ====================

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getDetails() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        Object details = authentication.getDetails();
        if (details instanceof Long) {
            return (Long) details;
        }
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, authentication.getName())
        );
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user.getId();
    }

    /**
     * 获取订单（校验买家身份）
     */
    private Order getOwnOrderAsBuyer(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        Long userId = getCurrentUserId();
        if (!order.getBuyerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return order;
    }

    /**
     * 获取订单（校验卖家身份）
     */
    private Order getOwnOrderAsSeller(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        Long userId = getCurrentUserId();
        if (!order.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return order;
    }

    /**
     * 执行取消数据操作（私有方法，由上层事务方法调用）
     */
    private void doCancel(Order order) {
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setCancelTime(LocalDateTime.now());
        orderMapper.updateById(order);

        Product product = productMapper.selectById(order.getProductId());
        if (product != null && product.getStatus() == ProductStatus.TRADING.getCode()) {
            product.setStatus(ProductStatus.ON_SALE.getCode());
            productMapper.updateById(product);
        }
    }

    /**
     * 分页查询订单（批量预加载用户，避免 N+1）
     */
    private PageResult<OrderVO> queryPage(OrderQueryDTO query, LambdaQueryWrapper<Order> wrapper) {
        Page<Order> page = new Page<>(query.getPageNum(), query.getPageSize());
        Page<Order> resultPage = orderMapper.selectPage(page, wrapper);

        // 批量查询所有 buyer 和 seller
        Set<Long> userIds = new HashSet<>();
        for (Order o : resultPage.getRecords()) {
            userIds.add(o.getBuyerId());
            userIds.add(o.getSellerId());
        }
        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            for (User u : users) {
                userMap.put(u.getId(), u);
            }
        }

        Map<Long, User> finalUserMap = userMap;
        List<OrderVO> voList = resultPage.getRecords().stream()
                .map(o -> buildOrderVO(o, finalUserMap))
                .collect(Collectors.toList());

        return PageResult.<OrderVO>builder()
                .records(voList)
                .total(resultPage.getTotal())
                .size(resultPage.getSize())
                .current(resultPage.getCurrent())
                .pages(resultPage.getPages())
                .build();
    }

    /** 单条构建（用于 createOrder / getOrderDetail） */
    private OrderVO buildOrderVO(Order order) {
        User buyer = userMapper.selectById(order.getBuyerId());
        User seller = userMapper.selectById(order.getSellerId());
        return buildOrderVO(order, buyer, seller);
    }

    /** 批量构建（用于 queryPage，从预加载 map 获取，避免 N+1） */
    private OrderVO buildOrderVO(Order order, Map<Long, User> userMap) {
        return buildOrderVO(order, userMap.get(order.getBuyerId()), userMap.get(order.getSellerId()));
    }

    private OrderVO buildOrderVO(Order order, User buyer, User seller) {

        return OrderVO.builder()
                .id(order.getId())
                .orderNo(order.getOrderNo())
                .productId(order.getProductId())
                .productTitle(order.getProductTitle())
                .productImage(order.getProductImage())
                .amount(order.getAmount())
                .status(order.getStatus())
                .statusDesc(OrderStatus.getDescByCode(order.getStatus()))
                .remark(order.getRemark())
                .payTime(order.getPayTime())
                .cancelTime(order.getCancelTime())
                .finishTime(order.getFinishTime())
                .createdAt(order.getCreatedAt())
                .buyer(buyer != null ? toUserVO(buyer) : null)
                .seller(seller != null ? toUserVO(seller) : null)
                .build();
    }

    private UserVO toUserVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .phone(user.getPhone())
                .email(user.getEmail())
                .role(user.getRole())
                .creditScore(user.getCreditScore())
                .build();
    }
}
