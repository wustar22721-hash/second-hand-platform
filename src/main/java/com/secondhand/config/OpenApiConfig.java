package com.secondhand.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 配置 — 分组 + JWT 鉴权
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "BearerAuth";

    // ==================== 全局 OpenAPI 信息 ====================

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("二手交易平台 API 文档")
                        .description("AI 二手交易平台 — 基于 Spring Boot 3 + LangChain4j 的智能二手交易系统")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("项目组")
                                .email("dev@second-hand.com")))
                // JWT Bearer 鉴权
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                                .name(SECURITY_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("输入登录返回的 JWT Token")));
    }

    // ==================== 分组：用户模块 ====================
    @Bean
    public GroupedOpenApi userGroup() {
        return GroupedOpenApi.builder()
                .group("用户模块")
                .displayName("用户认证")
                .pathsToMatch("/api/auth/**", "/api/user/**")
                .build();
    }

    // ==================== 分组：商品模块 ====================
    @Bean
    public GroupedOpenApi productGroup() {
        return GroupedOpenApi.builder()
                .group("商品模块")
                .displayName("商品 + 搜索 + 收藏 + 推荐")
                .pathsToMatch(
                        "/api/product/**",
                        "/api/category/**",
                        "/api/search/**",
                        "/api/favorite/**",
                        "/api/recommend/**",
                        "/api/history/**"
                )
                .build();
    }

    // ==================== 分组：订单模块 ====================
    @Bean
    public GroupedOpenApi orderGroup() {
        return GroupedOpenApi.builder()
                .group("订单模块")
                .displayName("订单交易")
                .pathsToMatch("/api/order/**")
                .build();
    }

    // ==================== 分组：IM 模块 ====================
    @Bean
    public GroupedOpenApi imGroup() {
        return GroupedOpenApi.builder()
                .group("IM模块")
                .displayName("即时消息")
                .pathsToMatch("/api/message/**")
                .build();
    }

    // ==================== 分组：管理后台 ====================
    @Bean
    public GroupedOpenApi adminGroup() {
        return GroupedOpenApi.builder()
                .group("管理后台")
                .displayName("管理员 + 举报 + 审核 + 仪表盘")
                .pathsToMatch("/api/admin/**", "/api/report")
                .build();
    }
}
