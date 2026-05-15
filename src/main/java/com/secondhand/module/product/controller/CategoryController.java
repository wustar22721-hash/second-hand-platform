package com.secondhand.module.product.controller;

import com.secondhand.common.result.Result;
import com.secondhand.module.product.service.ProductService;
import com.secondhand.module.product.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类控制器 — 查询商品分类树
 */
@Slf4j
@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
@Tag(name = "分类接口", description = "商品分类查询")
public class CategoryController {

    private final ProductService productService;

    /**
     * 获取分类树
     */
    @GetMapping("/tree")
    @Operation(summary = "获取分类树", description = "返回两级商品分类树结构")
    public Result<List<CategoryVO>> getCategoryTree() {
        List<CategoryVO> tree = productService.getCategoryTree();
        return Result.ok(tree);
    }
}
