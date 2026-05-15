package com.secondhand.module.product.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.product.service.BrowseHistoryService;
import com.secondhand.module.product.service.RecommendationService;
import com.secondhand.module.product.vo.ProductBehaviorVO;
import com.secondhand.module.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 推荐 + 浏览历史控制器
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "推荐与历史", description = "热门推荐、个性化推荐、浏览历史")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final BrowseHistoryService browseHistoryService;

    /**
     * 热门商品
     */
    @GetMapping("/api/recommend/hot")
    @Operation(summary = "热门商品", description = "基于 Redis 热度排行榜返回 TopN 热门商品")
    public Result<List<ProductVO>> hot(
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "10") Integer limit) {
        List<ProductVO> list = recommendationService.getHotProducts(limit);
        return Result.ok(list);
    }

    /**
     * 个性化推荐
     */
    @GetMapping("/api/recommend/guess")
    @Operation(summary = "个性化推荐", description = "基于用户浏览/收藏/点赞的分类偏好推荐同分类热门商品")
    public Result<List<ProductVO>> guess(
            @Parameter(description = "返回数量") @RequestParam(defaultValue = "10") Integer limit) {
        List<ProductVO> list = recommendationService.getGuessProducts(limit);
        return Result.ok(list);
    }

    /**
     * 浏览历史
     */
    @GetMapping("/api/history/list")
    @Operation(summary = "浏览历史", description = "查看当前用户的浏览历史记录")
    public Result<PageResult<ProductVO>> historyList(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<ProductVO> page = browseHistoryService.getHistoryList(pageNum, pageSize);
        return Result.ok(page);
    }

    /**
     * 商品行为统计
     */
    @GetMapping("/api/product/behavior/{productId}")
    @Operation(summary = "商品行为统计", description = "获取商品的热度分数、点赞/收藏状态、浏览统计")
    public Result<ProductBehaviorVO> behavior(
            @Parameter(description = "商品ID") @PathVariable Long productId) {
        ProductBehaviorVO vo = recommendationService.getProductBehavior(productId);
        return Result.ok(vo);
    }
}
