# second-hand-platform

## 项目介绍

**AI 二手交易平台** — 面向校园/社区的二手商品交易系统，支持用户发布、浏览、购买二手商品，并集成 **AI 智能客服导购 Agent**，提供商品推荐、议价辅助、售后咨询等智能服务。

核心亮点：**LangChain4j + Function Calling + RAG** 驱动的智能客服，具备商品搜索、订单查询、平台规则问答等能力，流式 SSE 响应 + Redis 对话记忆。

## 技术栈

| 技术 | 说明 |
|------|------|
| Java 17 | 主开发语言 |
| Spring Boot 3.2.x | Web 框架 |
| Spring Security + JWT | 认证鉴权 |
| MyBatis-Plus 3.5.x | ORM 框架 |
| MySQL 8.0 | 主数据库 |
| Redis 7.x | 缓存 / Session / 限流 |
| RabbitMQ 3.x | 消息队列（延迟订单、ES 同步） |
| MinIO | 图片/文件对象存储 |
| Elasticsearch 8.x | 商品全文搜索 |
| LangChain4j | AI Agent 框架 |
| Knife4j | API 文档 |

## 目录结构

```
src/main/java/com/secondhand/
├── SecondHandApplication.java        # 启动类
├── common/
│   ├── result/                       # 统一响应
│   ├── exception/                    # 全局异常处理
│   ├── enums/                        # 枚举类
│   └── utils/                        # 工具类
├── config/                           # 配置类
├── module/
│   ├── user/                         # 用户模块
│   ├── product/                      # 商品模块
│   ├── order/                        # 订单模块
│   ├── message/                      # 即时消息模块
│   ├── review/                       # 评价模块
│   └── agent/                        # AI Agent 模块
└── admin/                            # 管理后台
```

## 模块说明

| 模块 | 功能 |
|------|------|
| **用户模块** | 注册、登录（JWT）、个人信息管理、用户主页 |
| **商品模块** | 发布/编辑/下架、分类筛选、ES 全文搜索、收藏、图片上传 MinIO |
| **订单模块** | 创建→支付→确认收货→评价，退款、超时自动取消（RabbitMQ 延迟队列） |
| **消息模块** | WebSocket 实时私聊，文字/图片/商品卡片 |
| **评价模块** | 交易完成后买卖互评 |
| **AI Agent** | 意图识别、商品推荐、议价建议、售后咨询、RAG 平台问答 |
| **管理后台** | 用户管理、商品审核、订单管理、数据统计 |

## 启动方式

### 1. 前置条件

- JDK 17+
- Maven 3.8+
- Docker Desktop（Windows/Mac）或 Docker Engine + Docker Compose（Linux）

### 2. 配置环境变量（可选）

项目根目录下的 `.env` 文件包含所有中间件的连接信息，可按需修改密码和端口：

```bash
# 查看/编辑环境变量
cat .env
```

### 3. 启动中间件（Docker）

```bash
cd second-hand-platform
docker compose up -d
```

首次启动会自动：
- 执行 `src/main/resources/db/init.sql` 初始化所有数据库表
- 创建 MinIO 存储桶 `second-hand`

启动后端口：

| 服务 | 端口 | 管理界面 | 账号/密码 |
|------|------|----------|-----------|
| MySQL | 3306 | - | root / root123 |
| Redis | 6379 | - | redis123 |
| RabbitMQ | 5672 | 15672 (Web UI) | admin / admin123 |
| Elasticsearch | 9200 | - | 无认证 |
| Kibana | 5601 | http://localhost:5601 | 无认证 |
| MinIO | 9000 | 9001 (Console) | minioadmin / minioadmin |

### 4. 安装 IK 分词器

```bash
# 进入 ES 容器，安装 IK 分词插件
docker exec -it second-hand-elasticsearch bash
./bin/elasticsearch-plugin install https://get.infini.cloud/elasticsearch/analysis-ik/8.11.0
exit
docker restart second-hand-elasticsearch
```

### 5. 启动应用

```bash
mvn spring-boot:run
```

启动后访问：

- API 文档（Knife4j）：http://localhost:8080/doc.html
- Swagger UI：http://localhost:8080/swagger-ui.html

### 6. 常用 Docker 命令

```bash
# 查看服务状态
docker compose ps

# 查看所有服务日志
docker compose logs -f

# 查看单个服务日志
docker compose logs -f mysql

# 停止所有服务
docker compose down

# 停止并清除数据卷（重置数据库）
docker compose down -v
```

## 开发计划

1. **Phase 1（Week 1-2）** — 基础框架搭建，用户模块，商品基础接口
2. **Phase 2（Week 3-4）** — 完善商品功能，ES 搜索，订单完整流程
3. **Phase 3（Week 5-6）** — WebSocket 消息，AI Agent 集成
4. **Phase 4（Week 7-8）** — 管理后台，缓存优化，测试完善
