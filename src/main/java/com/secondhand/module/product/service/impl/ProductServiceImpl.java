package com.secondhand.module.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.PageResult;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.product.dto.ProductPublishDTO;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.dto.ProductUpdateDTO;
import com.secondhand.module.product.entity.Category;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.es.EsSyncType;
import com.secondhand.module.product.es.ProductEsProducer;
import com.secondhand.module.product.service.BrowseHistoryService;
import com.secondhand.module.product.mapper.CategoryMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.ProductService;
import com.secondhand.module.product.vo.CategoryVO;
import com.secondhand.module.product.vo.ProductDetailVO;
import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import com.secondhand.module.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 商品服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ProductEsProducer productEsProducer;
    private final BrowseHistoryService browseHistoryService;

    /** 匿名列表查询时返回的在售状态 */
    private static final int STATUS_ON_SALE = 1;

    // ==================== 发布商品 ====================

    @Override
    @Transactional
    public void publishProduct(ProductPublishDTO dto) {
        Long userId = getCurrentUserId();

        Product product = Product.builder()
                .sellerId(userId)
                .title(dto.getTitle())
                .description(dto.getDescription())
                .categoryId(dto.getCategoryId())
                .price(dto.getPrice())
                .originalPrice(dto.getOriginalPrice())
                .conditionLevel(dto.getConditionLevel())
                .images(dto.getImages())
                .coverImage(dto.getCoverImage() != null ? dto.getCoverImage()
                        : (dto.getImages() != null && !dto.getImages().isEmpty() ? dto.getImages().get(0) : null))
                .location(dto.getLocation())
                .tags(dto.getTags())
                .status(0)     // 默认：待审核
                .viewCount(0)
                .likeCount(0)
                .build();

        productMapper.insert(product);
        log.info("商品发布成功: id={}, sellerId={}", product.getId(), userId);

        // 异步同步 ES（仅当直接上架时写入，待审核不写入）
        if (product.getStatus() == 1) {
            productEsProducer.sendSyncMessage(product.getId(), EsSyncType.CREATE);
        }
    }

    // ==================== 编辑商品 ====================

    @Override
    @Transactional
    public void updateProduct(Long productId, ProductUpdateDTO dto) {
        Product product = getOwnProduct(productId);

        // 已售出商品不可修改
        if (product.getStatus() == 2) {
            throw new BusinessException(ResultCode.PRODUCT_SOLD_OUT);
        }

        // 只更新非空字段
        if (dto.getTitle() != null) product.setTitle(dto.getTitle());
        if (dto.getDescription() != null) product.setDescription(dto.getDescription());
        if (dto.getCategoryId() != null) product.setCategoryId(dto.getCategoryId());
        if (dto.getPrice() != null) product.setPrice(dto.getPrice());
        if (dto.getOriginalPrice() != null) product.setOriginalPrice(dto.getOriginalPrice());
        if (dto.getConditionLevel() != null) product.setConditionLevel(dto.getConditionLevel());
        if (dto.getImages() != null) product.setImages(dto.getImages());
        if (dto.getCoverImage() != null) product.setCoverImage(dto.getCoverImage());
        if (dto.getLocation() != null) product.setLocation(dto.getLocation());
        if (dto.getTags() != null) product.setTags(dto.getTags());

        productMapper.updateById(product);
        log.info("商品编辑成功: id={}", productId);

        // 异步同步 ES
        if (product.getStatus() == 1) {
            productEsProducer.sendSyncMessage(productId, EsSyncType.UPDATE);
        } else {
            productEsProducer.sendSyncMessage(productId, EsSyncType.DELETE);
        }
    }

    // ==================== 删除商品 ====================

    @Override
    @Transactional
    public void deleteProduct(Long productId) {
        getOwnProduct(productId); // 校验所有权
        productMapper.deleteById(productId);
        log.info("商品删除成功: id={}", productId);

        // 异步同步 ES：删除
        productEsProducer.sendSyncMessage(productId, EsSyncType.DELETE);
    }

    // ==================== 商品详情 ====================

    @Override
    public ProductDetailVO getProductDetail(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }

        // 浏览量 +1
        product.setViewCount(product.getViewCount() + 1);
        productMapper.updateById(product);

        // 记录浏览历史（含 Redis 热度 +1）
        try {
            browseHistoryService.recordBrowse(getCurrentUserId(), productId);
        } catch (Exception e) {
            // 匿名用户不记录
        }

        // 查询卖家信息
        User seller = userMapper.selectById(product.getSellerId());

        // 查询分类名称
        String categoryName = "";
        Category category = categoryMapper.selectById(product.getCategoryId());
        if (category != null) {
            categoryName = category.getName();
        }

        return ProductDetailVO.builder()
                .id(product.getId())
                .title(product.getTitle())
                .description(product.getDescription())
                .categoryId(product.getCategoryId())
                .categoryName(categoryName)
                .price(product.getPrice())
                .originalPrice(product.getOriginalPrice())
                .conditionLevel(product.getConditionLevel())
                .images(product.getImages())
                .coverImage(product.getCoverImage())
                .status(product.getStatus())
                .viewCount(product.getViewCount())
                .likeCount(product.getLikeCount())
                .location(product.getLocation())
                .tags(product.getTags())
                .createdAt(product.getCreatedAt())
                .seller(seller != null ? toUserVO(seller) : null)
                .build();
    }

    // ==================== 商品列表（分页 + 筛选 + 排序） ====================

    @Override
    public PageResult<ProductVO> getProductList(ProductQueryDTO query) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        // 仅展示在售商品
        wrapper.eq(Product::getStatus, STATUS_ON_SALE);

        // 分类筛选
        if (query.getCategoryId() != null) {
            wrapper.eq(Product::getCategoryId, query.getCategoryId());
        }

        // 价格区间
        if (query.getMinPrice() != null) {
            wrapper.ge(Product::getPrice, query.getMinPrice());
        }
        if (query.getMaxPrice() != null) {
            wrapper.le(Product::getPrice, query.getMaxPrice());
        }

        // 新旧程度
        if (query.getConditionLevel() != null) {
            wrapper.eq(Product::getConditionLevel, query.getConditionLevel());
        }

        // 关键词搜索（模糊匹配标题）
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            wrapper.like(Product::getTitle, query.getKeyword());
        }

        // 排序
        String sortBy = query.getSortBy();
        if ("priceAsc".equals(sortBy)) {
            wrapper.orderByAsc(Product::getPrice);
        } else if ("priceDesc".equals(sortBy)) {
            wrapper.orderByDesc(Product::getPrice);
        } else if ("views".equals(sortBy)) {
            wrapper.orderByDesc(Product::getViewCount);
        } else {
            // 默认：最新发布
            wrapper.orderByDesc(Product::getCreatedAt);
        }

        // 分页查询
        Page<Product> page = new Page<>(query.getPageNum(), query.getPageSize());
        Page<Product> resultPage = productMapper.selectPage(page, wrapper);

        // 转换 VO
        List<ProductVO> voList = resultPage.getRecords().stream()
                .map(this::toProductVO)
                .collect(Collectors.toList());

        return PageResult.<ProductVO>builder()
                .records(voList)
                .total(resultPage.getTotal())
                .size(resultPage.getSize())
                .current(resultPage.getCurrent())
                .pages(resultPage.getPages())
                .build();
    }

    // ==================== 我的发布 ====================

    @Override
    public PageResult<ProductVO> getMyProducts(Integer pageNum, Integer pageSize) {
        Long userId = getCurrentUserId();

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Product::getSellerId, userId);
        wrapper.orderByDesc(Product::getCreatedAt);

        Page<Product> page = new Page<>(pageNum, pageSize);
        Page<Product> resultPage = productMapper.selectPage(page, wrapper);

        List<ProductVO> voList = resultPage.getRecords().stream()
                .map(this::toProductVO)
                .collect(Collectors.toList());

        return PageResult.<ProductVO>builder()
                .records(voList)
                .total(resultPage.getTotal())
                .size(resultPage.getSize())
                .current(resultPage.getCurrent())
                .pages(resultPage.getPages())
                .build();
    }

    // ==================== 修改商品状态 ====================

    @Override
    @Transactional
    public void updateProductStatus(Long productId, Integer status) {
        Product product = getOwnProduct(productId);
        product.setStatus(status);
        productMapper.updateById(product);
        log.info("商品状态更新: id={}, status={}", productId, status);

        // 异步同步 ES：在售则写入，否则删除
        if (status == 1) {
            productEsProducer.sendSyncMessage(productId, EsSyncType.CREATE);
        } else {
            productEsProducer.sendSyncMessage(productId, EsSyncType.DELETE);
        }
    }

    // ==================== 分类树 ====================

    @Override
    public List<CategoryVO> getCategoryTree() {
        List<Category> allCategories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSort)
        );

        // 按 parentId 分组
        Map<Integer, List<Category>> parentIdMap = allCategories.stream()
                .collect(Collectors.groupingBy(Category::getParentId));

        // 构建树：顶层 parentId == 0
        List<CategoryVO> tree = new ArrayList<>();
        List<Category> topCategories = parentIdMap.getOrDefault(0, new ArrayList<>());

        for (Category top : topCategories) {
            CategoryVO vo = toCategoryVO(top);
            List<Category> children = parentIdMap.getOrDefault(top.getId(), new ArrayList<>());
            vo.setChildren(children.stream().map(this::toCategoryVO).collect(Collectors.toList()));
            tree.add(vo);
        }

        return tree;
    }

    // ==================== 内部工具方法 ====================

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getDetails() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        Object details = authentication.getDetails();
        if (details instanceof Long) {
            return (Long) details;
        }
        // fallback：从 username 查用户表
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, authentication.getName())
        );
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user.getId();
    }

    /**
     * 获取当前用户的商品（同时校验所有权）
     */
    private Product getOwnProduct(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ResultCode.PRODUCT_NOT_FOUND);
        }
        Long userId = getCurrentUserId();
        if (!product.getSellerId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return product;
    }

    /**
     * Product 实体 → ProductVO
     */
    private ProductVO toProductVO(Product product) {
        return ProductVO.builder()
                .id(product.getId())
                .title(product.getTitle())
                .price(product.getPrice())
                .originalPrice(product.getOriginalPrice())
                .coverImage(product.getCoverImage())
                .conditionLevel(product.getConditionLevel())
                .location(product.getLocation())
                .likeCount(product.getLikeCount())
                .viewCount(product.getViewCount())
                .images(product.getImages())
                .tags(product.getTags())
                .createdAt(product.getCreatedAt())
                .build();
    }

    /**
     * User 实体 → UserVO
     */
    private UserVO toUserVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .phone(user.getPhone())
                .email(user.getEmail())
                .role(user.getRole())
                .creditScore(user.getCreditScore())
                .build();
    }

    /**
     * Category 实体 → CategoryVO
     */
    private CategoryVO toCategoryVO(Category category) {
        return CategoryVO.builder()
                .id(category.getId())
                .name(category.getName())
                .icon(category.getIcon())
                .sort(category.getSort())
                .children(new ArrayList<>())
                .build();
    }
}
