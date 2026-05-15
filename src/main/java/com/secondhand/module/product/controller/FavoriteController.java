package com.secondhand.module.product.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.product.service.FavoriteService;
import com.secondhand.module.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 收藏控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
@Tag(name = "收藏接口", description = "商品收藏/取消收藏、收藏列表")
public class FavoriteController {

    private final FavoriteService favoriteService;

    /**
     * 切换收藏
     */
    @PostMapping("/{productId}")
    @Operation(summary = "切换收藏", description = "已收藏则取消，未收藏则新增。返回 true=已收藏 false=已取消")
    public Result<Boolean> toggle(
            @Parameter(description = "商品ID") @PathVariable Long productId) {
        boolean result = favoriteService.toggleFavorite(productId);
        return Result.ok(result);
    }

    /**
     * 收藏列表
     */
    @GetMapping("/list")
    @Operation(summary = "收藏列表", description = "查看当前用户的收藏商品列表")
    public Result<PageResult<ProductVO>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<ProductVO> page = favoriteService.getFavoriteList(pageNum, pageSize);
        return Result.ok(page);
    }
}
