package com.secondhand.module.product.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.service.ProductSearchService;
import com.secondhand.module.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 商品搜索控制器 — 基于 Elasticsearch 全文检索
 */
@Slf4j
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Tag(name = "搜索接口", description = "基于 Elasticsearch 的商品全文搜索")
public class ProductSearchController {

    private final ProductSearchService productSearchService;

    @GetMapping("/products")
    @Operation(summary = "搜索商品",
            description = "全文搜索在售商品，支持关键词高亮、多维度筛选和排序。title 命中权重高于 description。")
    public Result<PageResult<ProductVO>> search(
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "分类ID") @RequestParam(required = false) Integer categoryId,
            @Parameter(description = "最低价格") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "最高价格") @RequestParam(required = false) BigDecimal maxPrice,
            @Parameter(description = "新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹") @RequestParam(required = false) Integer conditionLevel,
            @Parameter(description = "商品所在地") @RequestParam(required = false) String location,
            @Parameter(description = "标签（逗号分隔）") @RequestParam(required = false) String tags,
            @Parameter(description = "排序：latest(最新)/priceAsc(价格升)/priceDesc(价格降)/views(浏览量)") @RequestParam(defaultValue = "latest") String sortBy,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        ProductQueryDTO query = ProductQueryDTO.builder()
                .keyword(keyword)
                .categoryId(categoryId)
                .minPrice(minPrice)
                .maxPrice(maxPrice)
                .conditionLevel(conditionLevel)
                .location(location)
                .tags(tags)
                .sortBy(sortBy)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .build();

        PageResult<ProductVO> page = productSearchService.searchProducts(query);
        return Result.ok(page);
    }
}
