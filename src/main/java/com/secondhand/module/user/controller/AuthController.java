package com.secondhand.module.user.controller;

import com.secondhand.common.result.Result;
import com.secondhand.module.user.dto.LoginDTO;
import com.secondhand.module.user.dto.RegisterDTO;
import com.secondhand.module.user.service.UserService;
import com.secondhand.module.user.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器 — 处理注册、登录、登出、Token 刷新
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证接口", description = "用户注册、登录、登出、Token 刷新")
public class AuthController {

    private final UserService userService;

    /**
     * 用户注册
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "创建新用户账号，用户名唯一，密码 BCrypt 加密")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto);
        return Result.ok();
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "验证用户名密码，返回 Access Token + Refresh Token")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        LoginVO loginVO = userService.login(dto);
        return Result.ok(loginVO);
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "清除 Redis 中的 Refresh Token")
    public Result<Void> logout() {
        userService.logout();
        return Result.ok();
    }

    /**
     * 刷新 Token
     */
    @PostMapping("/refresh")
    @Operation(summary = "刷新 Token", description = "使用 Refresh Token 换取新的 Access Token 和 Refresh Token")
    public Result<LoginVO> refresh(
            @Parameter(description = "Refresh Token", required = true)
            @RequestParam String refreshToken) {
        LoginVO loginVO = userService.refreshToken(refreshToken);
        return Result.ok(loginVO);
    }
}
