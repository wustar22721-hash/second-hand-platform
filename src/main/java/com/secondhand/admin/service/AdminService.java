package com.secondhand.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.admin.entity.*;
import com.secondhand.admin.mapper.*;
import com.secondhand.common.constant.RedisKeys;
import com.secondhand.common.enums.ProductStatus;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.ResultCode;
import com.secondhand.common.utils.JwtUtil;
import com.secondhand.module.order.entity.Order;
import com.secondhand.module.order.mapper.OrderMapper;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import com.secondhand.module.user.service.TokenRevocationService;
import com.secondhand.module.user.service.UserCacheService;
import com.secondhand.module.user.vo.LoginVO;
import com.secondhand.module.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * 管理后台核心服务 — 登录、统计、审核、封禁
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final ProductAuditMapper productAuditMapper;
    private final ReportMapper reportMapper;
    private final OrderMapper orderMapper;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;
    private final TokenRevocationService tokenRevocationService;
    private final UserCacheService userCacheService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    // ==================== 管理员登录 ====================

    public LoginVO adminLogin(String username, String password) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        if (!"ADMIN".equals(user.getRole()) && !"SUPER_ADMIN".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }

        long tokenVersion = tokenRevocationService.getVersion(user.getId());
        String token = JwtUtil.generateAccessToken(jwtSecret, user.getId(), user.getUsername(), user.getRole(), tokenVersion);
        String refreshToken = JwtUtil.generateRefreshToken(jwtSecret, user.getId(), user.getUsername(), user.getRole(), tokenVersion);

        redisTemplate.opsForValue().set(RedisKeys.REFRESH_TOKEN_PREFIX + user.getId(), refreshToken);

        return LoginVO.builder()
                .token(token).refreshToken(refreshToken)
                .expireTime(System.currentTimeMillis() + JwtUtil.ACCESS_TOKEN_EXPIRE)
                .userInfo(UserVO.builder().id(user.getId()).username(user.getUsername())
                        .nickname(user.getNickname()).role(user.getRole()).build())
                .build();
    }

    // ==================== 商品审核 ====================

    /**
     * 待审核商品列表
     */
    public List<Product> getPendingProducts() {
        return productMapper.selectList(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, ProductStatus.PENDING.getCode()));
    }

    @Transactional
    public void approveProduct(Long productId, Long auditorId) {
        Product product = productMapper.selectById(productId);
        if (product == null) throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        product.setStatus(ProductStatus.ON_SALE.getCode());
        productMapper.updateById(product);

        ProductAudit audit = ProductAudit.builder()
                .productId(productId).auditorId(auditorId).status(1).reason("审核通过").build();
        productAuditMapper.insert(audit);
        log.info("商品审核通过: productId={}", productId);
    }

    @Transactional
    public void rejectProduct(Long productId, Long auditorId, String reason) {
        Product product = productMapper.selectById(productId);
        if (product == null) throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        product.setStatus(ProductStatus.OFF_SHELF.getCode());
        productMapper.updateById(product);

        ProductAudit audit = ProductAudit.builder()
                .productId(productId).auditorId(auditorId).status(2).reason(reason).build();
        productAuditMapper.insert(audit);
        log.info("商品审核拒绝: productId={}, reason={}", productId, reason);
    }

    // ==================== 用户封禁 ====================

    @Transactional
    public void banUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        user.setStatus(0);
        userMapper.updateById(user);
        // 吊销所有已签发 Token + 清除用户缓存
        tokenRevocationService.revoke(userId);
        redisTemplate.delete(RedisKeys.refreshToken(userId));
        userCacheService.evict(userId);
        log.info("用户已被封禁并吊销Token: userId={}", userId);
    }

    @Transactional
    public void unbanUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        user.setStatus(1);
        userMapper.updateById(user);
        userCacheService.evict(userId);
        log.info("用户已解封: userId={}", userId);
    }

    // ==================== 举报处理 ====================

    public List<Report> getReportList(Integer pageNum, Integer pageSize) {
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Report> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
        return reportMapper.selectPage(page,
                new LambdaQueryWrapper<Report>().orderByDesc(Report::getCreatedAt)).getRecords();
    }

    @Transactional
    public void handleReport(Long reportId, String handleNote) {
        Report report = reportMapper.selectById(reportId);
        if (report == null) throw new BusinessException(404, "举报不存在");
        report.setStatus(1); // 已处理
        report.setHandleNote(handleNote);
        reportMapper.updateById(report);
        log.info("举报已处理: reportId={}", reportId);
    }

    // ==================== 仪表盘统计 ====================

    public Map<String, Object> getDashboard() {
        Map<String, Object> dashboard = new LinkedHashMap<>();

        // 用户总数
        dashboard.put("totalUsers", userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getRole, "USER")));

        // 商品总数（在售）
        dashboard.put("totalProducts", productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, ProductStatus.ON_SALE.getCode())));

        // 今日新增用户
        dashboard.put("todayNewUsers", userMapper.selectCount(
                new LambdaQueryWrapper<User>().between(User::getCreatedAt, todayStart(), todayEnd())));

        // 今日订单数
        dashboard.put("todayOrders", orderMapper.selectCount(
                new LambdaQueryWrapper<Order>().between(Order::getCreatedAt, todayStart(), todayEnd())));

        // GMV（总交易额，已完成）
        List<Order> completedOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, 3));
        BigDecimal gmv = completedOrders.stream()
                .map(Order::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        dashboard.put("gmv", gmv);

        // 在线人数
        Set<String> onlineKeys = redisTemplate.keys(RedisKeys.ONLINE_USER_PREFIX + "*");
        dashboard.put("onlineUsers", onlineKeys != null ? onlineKeys.size() : 0);

        // 待处理举报数
        dashboard.put("pendingReports", reportMapper.selectCount(
                new LambdaQueryWrapper<Report>().eq(Report::getStatus, 0)));

        // 待审核商品数
        dashboard.put("pendingAudits", productMapper.selectCount(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, ProductStatus.PENDING.getCode())));

        return dashboard;
    }

    private LocalDateTime todayStart() { return LocalDate.now().atStartOfDay(); }
    private LocalDateTime todayEnd() { return LocalDate.now().atTime(LocalTime.MAX); }
}
