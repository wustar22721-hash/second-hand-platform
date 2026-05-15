package com.secondhand.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.secondhand.admin.service.AdminService;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
@Tag(name = "管理后台-用户管理", description = "用户列表、封禁、解封")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminUserController {

    private final UserMapper userMapper;
    private final AdminService adminService;

    @GetMapping("/list")
    @Operation(summary = "用户列表", description = "查看所有用户")
    public Result<PageResult<User>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        Page<User> result = userMapper.selectPage(page,
                new LambdaQueryWrapper<User>().orderByDesc(User::getCreatedAt));
        PageResult<User> pr = PageResult.<User>builder()
                .records(result.getRecords()).total(result.getTotal())
                .size(result.getSize()).current(result.getCurrent()).pages(result.getPages()).build();
        return Result.ok(pr);
    }

    @PostMapping("/{id}/ban")
    @Operation(summary = "封禁用户")
    public Result<Void> ban(@PathVariable Long id) {
        adminService.banUser(id);
        return Result.ok();
    }

    @PostMapping("/{id}/unban")
    @Operation(summary = "解封用户")
    public Result<Void> unban(@PathVariable Long id) {
        adminService.unbanUser(id);
        return Result.ok();
    }
}
