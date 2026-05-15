package com.secondhand.module.product.controller;

import com.secondhand.common.result.Result;
import com.secondhand.module.product.service.ProductSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 管理后台 — ES 索引管理控制器（暂无 RBAC，登录即可访问）
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
@Tag(name = "ES 索引管理", description = "Elasticsearch 索引创建、重建、删除")
public class AdminSearchController {

    private final ProductSearchService productSearchService;

    /**
     * 创建索引
     */
    @PostMapping("/index/create")
    @Operation(summary = "创建 ES 索引", description = "创建 product_index 索引并配置 IK 分词 mapping")
    public Result<Void> createIndex() {
        productSearchService.createIndex();
        return Result.ok();
    }

    /**
     * 全量重建索引
     */
    @PostMapping("/index/rebuild")
    @Operation(summary = "全量重建索引", description = "从 MySQL 全量同步所有在售商品到 Elasticsearch")
    public Result<Void> rebuildIndex() {
        productSearchService.rebuildIndex();
        return Result.ok();
    }

    /**
     * 删除索引
     */
    @DeleteMapping("/index/delete")
    @Operation(summary = "删除 ES 索引", description = "删除整个 product_index 索引")
    public Result<Void> deleteIndex() {
        productSearchService.deleteIndex();
        return Result.ok();
    }
}
