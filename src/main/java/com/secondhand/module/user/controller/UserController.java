package com.secondhand.module.user.controller;

import com.secondhand.common.result.Result;
import com.secondhand.module.user.dto.UpdateProfileDTO;
import com.secondhand.module.user.service.UserService;
import com.secondhand.module.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 用户控制器 — 处理个人信息相关操作
 */
@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户接口", description = "个人信息查询与修改")
public class UserController {

    private final UserService userService;

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/profile")
    @Operation(summary = "获取个人信息", description = "返回当前登录用户的基本信息（不含密码）")
    public Result<UserVO> getProfile() {
        UserVO userVO = userService.getCurrentUser();
        return Result.ok(userVO);
    }

    /**
     * 修改个人信息
     */
    @PutMapping("/profile")
    @Operation(summary = "修改个人信息", description = "修改当前登录用户的昵称、手机、邮箱等，仅更新非空字段")
    public Result<Void> updateProfile(@Valid @RequestBody UpdateProfileDTO dto) {
        userService.updateProfile(dto);
        return Result.ok();
    }
}
