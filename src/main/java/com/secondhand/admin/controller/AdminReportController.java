package com.secondhand.admin.controller;

import com.secondhand.admin.entity.Report;
import com.secondhand.admin.service.AdminService;
import com.secondhand.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/report")
@RequiredArgsConstructor
@Tag(name = "管理后台-举报管理", description = "举报列表、处理举报")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminReportController {

    private final AdminService adminService;

    @GetMapping("/list")
    @Operation(summary = "举报列表")
    public Result<List<Report>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.ok(adminService.getReportList(pageNum, pageSize));
    }

    @PostMapping("/{id}/handle")
    @Operation(summary = "处理举报")
    public Result<Void> handle(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.handleReport(id, body.getOrDefault("handleNote", "已处理"));
        return Result.ok();
    }
}
