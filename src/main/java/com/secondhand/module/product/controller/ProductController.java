package com.secondhand.module.product.controller;

import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.Result;
import com.secondhand.module.product.dto.ProductPublishDTO;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.dto.ProductUpdateDTO;
import com.secondhand.module.product.service.FileService;
import com.secondhand.module.product.service.ProductLikeService;
import com.secondhand.module.product.service.ProductService;
import com.secondhand.module.product.vo.ProductDetailVO;
import com.secondhand.module.product.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 商品控制器 — 商品的发布、编辑、查询、状态管理
 */
@Slf4j
@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
@Tag(name = "商品接口", description = "商品发布、编辑、查询、状态管理")
public class ProductController {

    private final ProductService productService;
    private final FileService fileService;
    private final ProductLikeService productLikeService;

    // ==================== 商品 CRUD ====================

    /**
     * 发布商品
     */
    @PostMapping
    @Operation(summary = "发布商品", description = "发布一件二手商品，需要登录")
    public Result<Void> publish(@Valid @RequestBody ProductPublishDTO dto) {
        productService.publishProduct(dto);
        return Result.ok();
    }

    /**
     * 编辑商品
     */
    @PutMapping("/{id}")
    @Operation(summary = "编辑商品", description = "修改商品信息，只能修改自己的商品，已售出商品不可修改")
    public Result<Void> update(
            @Parameter(description = "商品ID") @PathVariable Long id,
            @Valid @RequestBody ProductUpdateDTO dto) {
        productService.updateProduct(id, dto);
        return Result.ok();
    }

    /**
     * 删除商品（逻辑删除）
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除商品", description = "逻辑删除商品，只能删除自己的商品")
    public Result<Void> delete(
            @Parameter(description = "商品ID") @PathVariable Long id) {
        productService.deleteProduct(id);
        return Result.ok();
    }

    /**
     * 商品详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "商品详情", description = "查看商品完整信息（含卖家信息），浏览量自动+1")
    public Result<ProductDetailVO> detail(
            @Parameter(description = "商品ID") @PathVariable Long id) {
        ProductDetailVO vo = productService.getProductDetail(id);
        return Result.ok(vo);
    }

    /**
     * 商品列表
     */
    @GetMapping("/list")
    @Operation(summary = "商品列表", description = "分页查询在售商品，支持分类、价格、新旧程度筛选和多种排序")
    public Result<PageResult<ProductVO>> list(@Valid ProductQueryDTO query) {
        PageResult<ProductVO> page = productService.getProductList(query);
        return Result.ok(page);
    }

    /**
     * 我的发布
     */
    @GetMapping("/my")
    @Operation(summary = "我的发布", description = "查看当前用户发布的商品列表")
    public Result<PageResult<ProductVO>> myProducts(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页大小") @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<ProductVO> page = productService.getMyProducts(pageNum, pageSize);
        return Result.ok(page);
    }

    /**
     * 修改商品状态
     */
    @PutMapping("/{id}/status")
    @Operation(summary = "修改商品状态", description = "上架/下架/标记售出，只能操作自己的商品")
    public Result<Void> updateStatus(
            @Parameter(description = "商品ID") @PathVariable Long id,
            @Parameter(description = "状态：1在售 3已下架") @RequestParam Integer status) {
        productService.updateProductStatus(id, status);
        return Result.ok();
    }

    // ==================== 点赞 ====================

    /**
     * 切换点赞
     */
    @PostMapping("/like/{id}")
    @Operation(summary = "切换点赞", description = "已点赞则取消，未点赞则新增。返回 true=已点赞 false=已取消")
    public Result<Boolean> toggleLike(
            @Parameter(description = "商品ID") @PathVariable Long id) {
        boolean result = productLikeService.toggleLike(id);
        return Result.ok(result);
    }

    // ==================== 图片上传 ====================

    /**
     * 上传商品图片
     */
    @PostMapping("/image")
    @Operation(summary = "上传商品图片", description = "上传商品图片至 MinIO，支持 jpg/png/webp，最大 5MB")
    public Result<String> uploadImage(
            @Parameter(description = "图片文件") @RequestParam("file") MultipartFile file) {
        String url = fileService.uploadImage(file);
        return Result.ok(url);
    }
}
