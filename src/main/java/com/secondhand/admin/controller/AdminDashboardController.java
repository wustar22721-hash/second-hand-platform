package com.secondhand.admin.controller;

import com.secondhand.admin.service.AdminService;
import com.secondhand.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "管理后台-仪表盘", description = "数据统计概览")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminDashboardController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    @Operation(summary = "管理后台仪表盘", description = "用户总数、商品总数、今日新增、GMV、在线人数等")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(adminService.getDashboard());
    }
}
