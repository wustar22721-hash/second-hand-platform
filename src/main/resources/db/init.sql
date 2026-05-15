# ==================== AI 二手交易平台 — 数据库初始化脚本 ====================
# 说明: docker-compose 启动 MySQL 时自动执行本脚本

-- 设置字符集
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

-- ==================== 创建数据库（已通过 docker-compose 指定，此处兜底） ====================
CREATE DATABASE IF NOT EXISTS second_hand
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE second_hand;

-- ==================== 用户表 ====================
CREATE TABLE IF NOT EXISTS t_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '用户名',
    password    VARCHAR(255) NOT NULL COMMENT '密码（BCrypt加密）',
    nickname    VARCHAR(50)  COMMENT '昵称',
    avatar      VARCHAR(500) COMMENT '头像URL',
    phone       VARCHAR(20)  COMMENT '手机号',
    email       VARCHAR(100) COMMENT '邮箱',
    gender      TINYINT DEFAULT 0 COMMENT '性别：0未知 1男 2女',
    status      TINYINT DEFAULT 1 COMMENT '状态：1正常 0禁用',
    credit_score INT DEFAULT 100 COMMENT '信用分',
    role        VARCHAR(20) DEFAULT 'USER' COMMENT '角色：USER/ADMIN',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ==================== 商品分类表 ====================
CREATE TABLE IF NOT EXISTS t_category (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    parent_id   INT DEFAULT 0 COMMENT '父分类ID，0为顶级',
    name        VARCHAR(50) NOT NULL COMMENT '分类名称',
    icon        VARCHAR(500) COMMENT '分类图标',
    sort        INT DEFAULT 0 COMMENT '排序',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- ==================== 商品表 ====================
CREATE TABLE IF NOT EXISTS t_product (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '商品ID',
    seller_id     BIGINT NOT NULL COMMENT '卖家用户ID',
    title         VARCHAR(200) NOT NULL COMMENT '商品标题',
    description   TEXT COMMENT '商品描述',
    category_id   INT NOT NULL COMMENT '分类ID',
    price         DECIMAL(10,2) NOT NULL COMMENT '售价',
    original_price DECIMAL(10,2) COMMENT '原价',
    condition_level TINYINT COMMENT '新旧程度：1几乎全新 2九成新 3八成新 4有使用痕迹',
    images        JSON COMMENT '图片URL列表（JSON数组）',
    cover_image   VARCHAR(500) COMMENT '封面图',
    status        TINYINT DEFAULT 0 COMMENT '状态：0待审核 1在售 2已售出 3已下架',
    view_count    INT DEFAULT 0 COMMENT '浏览次数',
    like_count    INT DEFAULT 0 COMMENT '收藏次数',
    location      VARCHAR(100) COMMENT '商品所在地',
    tags          VARCHAR(500) COMMENT '标签，逗号分隔',
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- ==================== 订单表 ====================
CREATE TABLE IF NOT EXISTS t_order (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no      VARCHAR(64) NOT NULL UNIQUE COMMENT '订单号',
    buyer_id      BIGINT NOT NULL COMMENT '买家ID',
    seller_id     BIGINT NOT NULL COMMENT '卖家ID',
    product_id    BIGINT NOT NULL COMMENT '商品ID',
    product_title VARCHAR(200) COMMENT '商品标题快照',
    product_image VARCHAR(500) COMMENT '商品图片快照',
    amount        DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    original_amount DECIMAL(10,2) COMMENT '原价',
    status        TINYINT DEFAULT 0 COMMENT '0待支付 1已支付 2已发货 3已完成 4已取消 5已退款',
    pay_type      TINYINT COMMENT '支付方式：1微信 2支付宝 3余额',
    pay_time      DATETIME COMMENT '支付时间',
    cancel_time   DATETIME COMMENT '取消时间',
    finish_time   DATETIME COMMENT '完成时间',
    delivery_type TINYINT DEFAULT 0 COMMENT '0线下自取 1快递',
    address_id    BIGINT COMMENT '收货地址ID（快递时使用）',
    remark        VARCHAR(500) COMMENT '买家备注',
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ==================== 收藏表 ====================
CREATE TABLE IF NOT EXISTS t_favorite (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_user_product (user_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- ==================== 浏览历史表 ====================
CREATE TABLE IF NOT EXISTS t_browse_history (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_br_user (user_id),
    INDEX idx_br_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='浏览历史表';

-- ==================== 点赞表 ====================
CREATE TABLE IF NOT EXISTS t_product_like (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT NOT NULL,
    product_id  BIGINT NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_like_user_product (user_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞表';

-- ==================== 会话表 ====================
CREATE TABLE IF NOT EXISTS t_conversation (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    buyer_id        BIGINT NOT NULL COMMENT '买家ID',
    seller_id       BIGINT NOT NULL COMMENT '卖家ID',
    product_id      BIGINT NOT NULL COMMENT '关联商品ID',
    last_message    VARCHAR(1000) COMMENT '最后一条消息',
    last_message_time DATETIME COMMENT '最后消息时间',
    buyer_unread_count INT DEFAULT 0 COMMENT '买家未读数',
    seller_unread_count INT DEFAULT 0 COMMENT '卖家未读数',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除',
    INDEX idx_conv_buyer (buyer_id),
    INDEX idx_conv_seller (seller_id),
    INDEX idx_conv_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';

-- ==================== 即时消息表 ====================
CREATE TABLE IF NOT EXISTS t_message (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL COMMENT '会话ID',
    sender_id       BIGINT NOT NULL COMMENT '发送者ID',
    receiver_id     BIGINT NOT NULL COMMENT '接收者ID',
    product_id      BIGINT NOT NULL COMMENT '关联商品ID',
    content         TEXT NOT NULL COMMENT '消息内容',
    message_type    VARCHAR(20) DEFAULT 'TEXT' COMMENT '消息类型：TEXT/IMAGE/SYSTEM',
    is_read         TINYINT DEFAULT 0 COMMENT '是否已读',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT DEFAULT 0 COMMENT '逻辑删除'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='即时消息表';

-- ==================== 评价表 ====================
CREATE TABLE IF NOT EXISTS t_review (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id    BIGINT NOT NULL UNIQUE,
    reviewer_id BIGINT NOT NULL COMMENT '评价人',
    reviewed_id BIGINT NOT NULL COMMENT '被评价人',
    product_id  BIGINT NOT NULL,
    score       TINYINT NOT NULL COMMENT '评分1-5',
    content     VARCHAR(1000) COMMENT '评价内容',
    images      JSON COMMENT '评价图片',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- ==================== AI 对话记录表 ====================
CREATE TABLE IF NOT EXISTS t_agent_conversation (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id         BIGINT NOT NULL COMMENT '用户ID',
    session_id      VARCHAR(100) NOT NULL COMMENT '对话会话ID',
    role            VARCHAR(20) NOT NULL COMMENT 'user/assistant',
    content         TEXT NOT NULL COMMENT '对话内容',
    intent          VARCHAR(50) COMMENT '识别意图：RECOMMEND/NEGOTIATE/AFTER_SALE/GENERAL',
    product_ids     JSON COMMENT '关联商品ID列表',
    tokens_used     INT COMMENT '消耗token数',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI对话记录表';

-- ==================== RBAC 表 ====================
CREATE TABLE IF NOT EXISTS t_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_name   VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_code   VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码：ADMIN/SUPER_ADMIN/USER',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS t_permission (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    permission_name VARCHAR(100) COMMENT '权限名称',
    permission_code VARCHAR(100) COMMENT '权限编码',
    path            VARCHAR(200) COMMENT '资源路径',
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

CREATE TABLE IF NOT EXISTS t_user_role (
    id      BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE IF NOT EXISTS t_role_permission (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- ==================== 审核表 ====================
CREATE TABLE IF NOT EXISTS t_product_audit (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id  BIGINT NOT NULL COMMENT '商品ID',
    auditor_id  BIGINT COMMENT '审核员ID',
    status      TINYINT DEFAULT 0 COMMENT '0待审核 1已通过 2已拒绝',
    reason      VARCHAR(500) COMMENT '审核原因',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品审核表';

-- ==================== 举报表 ====================
CREATE TABLE IF NOT EXISTS t_report (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    reporter_id BIGINT NOT NULL COMMENT '举报人ID',
    target_type VARCHAR(20) NOT NULL COMMENT '举报目标类型：PRODUCT/USER/MESSAGE',
    target_id   BIGINT NOT NULL COMMENT '举报目标ID',
    reason      VARCHAR(500) COMMENT '举报原因',
    status      TINYINT DEFAULT 0 COMMENT '0待处理 1已处理 2已驳回',
    handle_note VARCHAR(500) COMMENT '处理说明',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_report_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报表';

-- ==================== 敏感词表 ====================
CREATE TABLE IF NOT EXISTS t_sensitive_word (
    id    BIGINT PRIMARY KEY AUTO_INCREMENT,
    word  VARCHAR(100) NOT NULL COMMENT '敏感词',
    level TINYINT DEFAULT 1 COMMENT '1替换* 2拒绝发送'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词表';

-- ==================== 风控日志表 ====================
CREATE TABLE IF NOT EXISTS t_risk_log (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT COMMENT '用户ID',
    risk_type   VARCHAR(50) COMMENT '风控类型：MSG_FREQ/PUBLISH_FREQ/LOGIN_FAIL/SENSITIVE',
    detail      VARCHAR(500) COMMENT '详细信息',
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='风控日志表';

-- ==================== 创建索引 ====================
CREATE INDEX idx_product_seller ON t_product(seller_id);
CREATE INDEX idx_product_category ON t_product(category_id);
CREATE INDEX idx_product_status ON t_product(status);
CREATE INDEX idx_order_buyer ON t_order(buyer_id);
CREATE INDEX idx_order_seller ON t_order(seller_id);
CREATE INDEX idx_order_status ON t_order(status);
CREATE INDEX idx_message_conv ON t_message(conversation_id);
CREATE INDEX idx_agent_user_session ON t_agent_conversation(user_id, session_id);
