package com.secondhand.admin.controller;

import com.secondhand.admin.service.AdminService;
import com.secondhand.common.result.Result;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/product")
@RequiredArgsConstructor
@Tag(name = "管理后台-商品审核", description = "待审核列表、通过、拒绝")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminProductController {

    private final AdminService adminService;
    private final UserMapper userMapper;

    @GetMapping("/pending")
    @Operation(summary = "待审核商品列表")
    public Result<List<Product>> pending() {
        return Result.ok(adminService.getPendingProducts());
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "审核通过")
    public Result<Void> approve(@PathVariable Long id) {
        Long auditorId = getCurrentUserId();
        adminService.approveProduct(id, auditorId);
        return Result.ok();
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "审核拒绝")
    public Result<Void> reject(@PathVariable Long id,
                                @Parameter(description = "拒绝原因") @RequestBody Map<String, String> body) {
        Long auditorId = getCurrentUserId();
        adminService.rejectProduct(id, auditorId, body.getOrDefault("reason", "不符合平台规则"));
        return Result.ok();
    }

    private Long getCurrentUserId() {
        Object details = SecurityContextHolder.getContext().getAuthentication().getDetails();
        if (details instanceof Long) return (Long) details;
        return 0L;
    }
}
