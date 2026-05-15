package com.secondhand.module.product.service.impl;

import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.common.result.PageResult;
import com.secondhand.module.product.document.ProductDocument;
import com.secondhand.module.product.dto.ProductQueryDTO;
import com.secondhand.module.product.entity.Category;
import com.secondhand.module.product.entity.Product;
import com.secondhand.module.product.mapper.CategoryMapper;
import com.secondhand.module.product.mapper.ProductMapper;
import com.secondhand.module.product.service.ProductSearchService;
import com.secondhand.module.product.vo.ProductVO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品 ES 搜索服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSearchServiceImpl implements ProductSearchService {

    private final ElasticsearchOperations elasticsearchOperations;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;

    private static final String INDEX_NAME = "product_index";
    private static final IndexCoordinates INDEX = IndexCoordinates.of(INDEX_NAME);

    // ==================== 索引管理 ====================

    @Override
    public void createIndex() {
        // 先删除已存在的索引
        elasticsearchOperations.indexOps(INDEX).delete();
        // 创建索引（mapping 由 @Document 注解和实体类自动推断）
        elasticsearchOperations.indexOps(INDEX).create();
        elasticsearchOperations.indexOps(INDEX).putMapping(ProductDocument.class);
        log.info("ES 索引创建成功: {}", INDEX_NAME);
    }

    @Override
    public void deleteIndex() {
        elasticsearchOperations.indexOps(INDEX).delete();
        log.info("ES 索引已删除: {}", INDEX_NAME);
    }

    @Override
    public void rebuildIndex() {
        createIndex();

        List<Product> products = productMapper.selectList(
                new LambdaQueryWrapper<Product>().eq(Product::getStatus, 1)
        );

        if (products.isEmpty()) {
            log.info("ES 全量重建完成，0 条数据");
            return;
        }

        // 批量预加载 seller + category，避免 N+1 查询
        Set<Long> sellerIds = new HashSet<>();
        Set<Integer> categoryIds = new HashSet<>();
        for (Product p : products) {
            sellerIds.add(p.getSellerId());
            categoryIds.add(p.getCategoryId());
        }
        Map<Long, User> userMap = new HashMap<>();
        if (!sellerIds.isEmpty()) {
            for (User u : userMapper.selectBatchIds(sellerIds)) userMap.put(u.getId(), u);
        }
        Map<Integer, Category> catMap = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            for (Category c : categoryMapper.selectBatchIds(categoryIds)) catMap.put(c.getId(), c);
        }

        List<IndexQuery> queries = products.stream()
                .map(product -> new IndexQueryBuilder()
                        .withId(String.valueOf(product.getId()))
                        .withObject(toDocument(product, userMap, catMap))
                        .build())
                .collect(Collectors.toList());

        elasticsearchOperations.bulkIndex(queries, INDEX);
        log.info("ES 全量重建完成，同步 {} 条商品", products.size());
    }

    // ==================== 单文档操作 ====================

    @Override
    public void saveProductDocument(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null || product.getStatus() != 1) {
            deleteProductDocument(productId);
            return;
        }

        ProductDocument doc = toDocument(product);
        IndexQuery query = new IndexQueryBuilder()
                .withId(String.valueOf(productId))
                .withObject(doc)
                .build();
        elasticsearchOperations.index(query, INDEX);
        log.info("ES 文档写入成功: productId={}", productId);
    }

    @Override
    public void deleteProductDocument(Long productId) {
        elasticsearchOperations.delete(String.valueOf(productId), INDEX);
        log.info("ES 文档删除成功: productId={}", productId);
    }

    // ==================== 搜索 ====================

    @Override
    public PageResult<ProductVO> searchProducts(ProductQueryDTO query) {
        NativeQueryBuilder builder = NativeQuery.builder();

        // ---- 构建 BoolQuery ----
        BoolQuery.Builder boolBuilder = new BoolQuery.Builder();

        // 关键词搜索（title^3 + description）
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            boolBuilder.must(MultiMatchQuery.of(m -> m
                    .query(query.getKeyword())
                    .fields("title^3", "description")
                    .type(TextQueryType.BestFields)
            )._toQuery());
        }

        // 分类筛选
        if (query.getCategoryId() != null) {
            boolBuilder.filter(TermQuery.of(t -> t
                    .field("categoryId").value(query.getCategoryId())
            )._toQuery());
        }

        // 价格区间
        if (query.getMinPrice() != null || query.getMaxPrice() != null) {
            boolBuilder.filter(RangeQuery.of(r -> {
                RangeQuery.Builder rangeBuilder = new RangeQuery.Builder().field("price");
                if (query.getMinPrice() != null) {
                    rangeBuilder.gte(co.elastic.clients.json.JsonData.of(query.getMinPrice()));
                }
                if (query.getMaxPrice() != null) {
                    rangeBuilder.lte(co.elastic.clients.json.JsonData.of(query.getMaxPrice()));
                }
                return rangeBuilder;
            })._toQuery());
        }

        // 新旧程度
        if (query.getConditionLevel() != null) {
            boolBuilder.filter(TermQuery.of(t -> t
                    .field("conditionLevel").value(query.getConditionLevel())
            )._toQuery());
        }

        // 所在地
        if (query.getLocation() != null && !query.getLocation().isBlank()) {
            boolBuilder.filter(TermQuery.of(t -> t
                    .field("location").value(query.getLocation())
            )._toQuery());
        }

        // 标签搜索
        if (query.getTags() != null && !query.getTags().isBlank()) {
            String[] tagArr = query.getTags().split(",");
            for (String tag : tagArr) {
                String trimmed = tag.trim();
                if (!trimmed.isEmpty()) {
                    boolBuilder.filter(TermQuery.of(t -> t
                            .field("tags").value(trimmed)
                    )._toQuery());
                }
            }
        }

        builder.withQuery(boolBuilder.build()._toQuery());

        // ---- 排序 ----
        builder.withSort(s -> s.field(f -> {
            String sortBy = query.getSortBy();
            if ("priceAsc".equals(sortBy)) {
                return f.field("price").order(SortOrder.Asc);
            } else if ("priceDesc".equals(sortBy)) {
                return f.field("price").order(SortOrder.Desc);
            } else if ("views".equals(sortBy)) {
                return f.field("viewCount").order(SortOrder.Desc);
            }
            return f.field("createdAt").order(SortOrder.Desc);
        }));

        // ---- 分页 ----
        builder.withPageable(PageRequest.of(query.getPageNum() - 1, query.getPageSize()));

        // ---- 高亮 ----
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            org.springframework.data.elasticsearch.core.query.highlight.HighlightFieldParameters params =
                    org.springframework.data.elasticsearch.core.query.highlight.HighlightFieldParameters.builder()
                            .withFragmentSize(200)
                            .withNumberOfFragments(1)
                            .build();
            org.springframework.data.elasticsearch.core.query.highlight.HighlightField highlightField =
                    new org.springframework.data.elasticsearch.core.query.highlight.HighlightField("title");
            org.springframework.data.elasticsearch.core.query.highlight.Highlight highlight =
                    new org.springframework.data.elasticsearch.core.query.highlight.Highlight(
                            List.of(highlightField)
                    );
            builder.withHighlightQuery(
                    new org.springframework.data.elasticsearch.core.query.HighlightQuery(highlight, ProductDocument.class)
            );
        }

        // ---- 执行搜索 ----
        NativeQuery nativeQuery = builder.build();
        SearchHits<ProductDocument> searchHits = elasticsearchOperations.search(nativeQuery, ProductDocument.class, INDEX);

        // ---- 转换为 VO ----
        List<ProductVO> voList = searchHits.getSearchHits().stream()
                .map(hit -> {
                    ProductDocument doc = hit.getContent();
                    ProductVO vo = ProductVO.builder()
                            .id(doc.getId())
                            .title(doc.getTitle())
                            .price(doc.getPrice())
                            .coverImage(doc.getCoverImage())
                            .conditionLevel(doc.getConditionLevel())
                            .location(doc.getLocation())
                            .likeCount(doc.getLikeCount())
                            .viewCount(doc.getViewCount())
                            .images(doc.getImages())
                            .tags(doc.getTags() != null ? String.join(",", doc.getTags()) : null)
                            .createdAt(doc.getCreatedAt())
                            .build();

                    // 替换高亮标题
                    List<String> titleHighlights = hit.getHighlightField("title");
                    if (titleHighlights != null && !titleHighlights.isEmpty()) {
                        vo.setTitle(titleHighlights.get(0));
                    }

                    return vo;
                })
                .collect(Collectors.toList());

        long totalHits = searchHits.getTotalHits();
        long pages = (totalHits + query.getPageSize() - 1) / query.getPageSize();

        return PageResult.<ProductVO>builder()
                .records(voList)
                .total(totalHits)
                .size((long) query.getPageSize())
                .current((long) query.getPageNum())
                .pages(pages)
                .build();
    }

    // ==================== 内部工具方法 ====================

    /** 单条文档转换（用于 saveProductDocument） */
    private ProductDocument toDocument(Product product) {
        User seller = userMapper.selectById(product.getSellerId());
        Category category = categoryMapper.selectById(product.getCategoryId());
        return buildDocument(product, seller, category);
    }

    /** 批量文档转换（用于 rebuildIndex，从预加载 Map 获取） */
    private ProductDocument toDocument(Product product, Map<Long, User> userMap, Map<Integer, Category> catMap) {
        return buildDocument(product,
                userMap.get(product.getSellerId()),
                catMap.get(product.getCategoryId()));
    }

    private ProductDocument buildDocument(Product product, User seller, Category category) {
        List<String> tagList = new ArrayList<>();
        if (product.getTags() != null && !product.getTags().isBlank()) {
            for (String part : product.getTags().split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) tagList.add(trimmed);
            }
        }
        return ProductDocument.builder()
                .id(product.getId())
                .title(product.getTitle())
                .description(product.getDescription() != null ? product.getDescription() : "")
                .categoryId(product.getCategoryId())
                .categoryName(category != null ? category.getName() : "")
                .price(product.getPrice())
                .conditionLevel(product.getConditionLevel())
                .coverImage(product.getCoverImage())
                .images(product.getImages())
                .sellerId(product.getSellerId())
                .sellerName(seller != null ? seller.getNickname() : "")
                .location(product.getLocation())
                .tags(tagList)
                .status(product.getStatus())
                .viewCount(product.getViewCount())
                .likeCount(product.getLikeCount())
                .createdAt(product.getCreatedAt())
                .build();
    }
}
