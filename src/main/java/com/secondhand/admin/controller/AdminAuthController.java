package com.secondhand.admin.controller;

import com.secondhand.admin.service.AdminService;
import com.secondhand.common.result.Result;
import com.secondhand.module.user.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "管理员认证", description = "管理员登录")
public class AdminAuthController {

    private final AdminService adminService;

    @PostMapping("/login")
    @Operation(summary = "管理员登录", description = "管理员账号登录，需角色为 ADMIN 或 SUPER_ADMIN")
    public Result<LoginVO> login(@RequestBody Map<String, String> body) {
        LoginVO vo = adminService.adminLogin(body.get("username"), body.get("password"));
        return Result.ok(vo);
    }
}
