package com.secondhand.admin.controller;

import com.secondhand.admin.service.ReportService;
import com.secondhand.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 举报控制器（用户端）
 */
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
@Tag(name = "举报接口", description = "用户提交举报")
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    @Operation(summary = "提交举报", description = "举报商品/用户/消息。targetType: PRODUCT/USER/MESSAGE")
    public Result<Void> submit(@RequestBody Map<String, String> body) {
        reportService.submitReport(
                body.get("targetType"),
                Long.parseLong(body.get("targetId")),
                body.get("reason"));
        return Result.ok();
    }
}
