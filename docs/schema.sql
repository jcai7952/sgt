-- ============================================================
-- SGT 搜广推项目 - 数据库建表脚本 (MySQL 8.0)
-- 数据库: sgt_db
-- 字符集: utf8mb4
-- ============================================================

CREATE DATABASE IF NOT EXISTS `sgt_db`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `sgt_db`;

-- ============================================================
-- 1. 用户认证表
-- ============================================================
DROP TABLE IF EXISTS `sgt_user`;
CREATE TABLE `sgt_user` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`      VARCHAR(64)  NOT NULL COMMENT '用户名（唯一）',
    `password`      VARCHAR(128) NOT NULL COMMENT 'BCrypt 加密密码',
    `email`         VARCHAR(128)          DEFAULT NULL COMMENT '邮箱（唯一，可空）',
    `phone`         VARCHAR(32)           DEFAULT NULL COMMENT '手机号（唯一，可空）',
    `nickname`      VARCHAR(64)           DEFAULT NULL COMMENT '昵称',
    `avatar`        VARCHAR(256)          DEFAULT NULL COMMENT '头像 URL',
    `role`          VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色：USER / ADMIN',
    `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0-禁用 1-正常',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`),
    UNIQUE KEY `uk_phone` (`phone`),
    KEY `idx_role` (`role`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户认证表';


-- ============================================================
-- 2. 商品表
-- ============================================================
DROP TABLE IF EXISTS `sgt_product`;
CREATE TABLE `sgt_product` (
    `id`            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`          VARCHAR(256)   NOT NULL COMMENT '商品名称',
    `description`   TEXT                    COMMENT '商品描述',
    `price`         DECIMAL(12,2)  NOT NULL DEFAULT 0.00 COMMENT '售价',
    `category`      VARCHAR(64)             DEFAULT NULL COMMENT '商品类目',
    `brand`         VARCHAR(64)             DEFAULT NULL COMMENT '品牌',
    `tags`          VARCHAR(256)            DEFAULT NULL COMMENT '标签（逗号分隔）',
    `image_url`     VARCHAR(512)            DEFAULT NULL COMMENT '主图 URL',
    `stock`         INT            NOT NULL DEFAULT 0 COMMENT '库存',
    `sales`         INT            NOT NULL DEFAULT 0 COMMENT '销量',
    `rating`        DOUBLE                  DEFAULT 0.0 COMMENT '评分 (0.0~5.0)',
    `deleted`       TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除：0-正常 1-已删除',
    `create_time`   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category`),
    KEY `idx_brand` (`brand`),
    KEY `idx_price` (`price`),
    KEY `idx_sales` (`sales`),
    KEY `idx_rating` (`rating`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品表';


-- ============================================================
-- 3. 订单表
-- ============================================================
DROP TABLE IF EXISTS `sgt_order`;
CREATE TABLE `sgt_order` (
    `id`            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_no`      VARCHAR(32)    NOT NULL COMMENT '订单号（唯一）',
    `user_id`       BIGINT         NOT NULL COMMENT '用户 ID',
    `total_amount`  DECIMAL(12,2)  NOT NULL DEFAULT 0.00 COMMENT '订单总金额',
    `status`        TINYINT        NOT NULL DEFAULT 0 COMMENT '状态：0-待支付 1-已支付 2-已发货 3-已完成 4-已取消',
    `address`       VARCHAR(512)            DEFAULT NULL COMMENT '收货地址',
    `pay_type`      VARCHAR(16)             DEFAULT NULL COMMENT '支付方式：ALIPAY / WECHAT / BANK',
    `pay_time`      DATETIME                DEFAULT NULL COMMENT '支付时间',
    `create_time`   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';


-- ============================================================
-- 4. 订单明细表
-- ============================================================
DROP TABLE IF EXISTS `sgt_order_item`;
CREATE TABLE `sgt_order_item` (
    `id`            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_id`      BIGINT         NOT NULL COMMENT '订单 ID',
    `product_id`    BIGINT         NOT NULL COMMENT '商品 ID',
    `product_name`  VARCHAR(256)   NOT NULL COMMENT '商品名称快照',
    `price`         DECIMAL(12,2)  NOT NULL DEFAULT 0.00 COMMENT '单价快照',
    `quantity`      INT            NOT NULL DEFAULT 1 COMMENT '购买数量',
    `create_time`   DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细表';


-- ============================================================
-- 5. 购物车表
-- ============================================================
DROP TABLE IF EXISTS `sgt_cart`;
CREATE TABLE `sgt_cart` (
    `id`            BIGINT    NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT    NOT NULL COMMENT '用户 ID',
    `product_id`    BIGINT    NOT NULL COMMENT '商品 ID',
    `quantity`      INT       NOT NULL DEFAULT 1 COMMENT '数量',
    `checked`       TINYINT   NOT NULL DEFAULT 1 COMMENT '0-未勾选 1-已勾选',
    `create_time`   DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车表';


-- ============================================================
-- 6. 广告表
-- ============================================================
DROP TABLE IF EXISTS `sgt_ad`;
CREATE TABLE `sgt_ad` (
    `id`            BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    `product_id`    BIGINT                  DEFAULT NULL COMMENT '关联商品 ID',
    `slot_id`       BIGINT                  DEFAULT NULL COMMENT '广告位 ID',
    `title`         VARCHAR(256)            DEFAULT NULL COMMENT '广告标题',
    `image_url`     VARCHAR(512)            DEFAULT NULL COMMENT '广告素材 URL',
    `target_url`    VARCHAR(512)            DEFAULT NULL COMMENT '落地页 URL',
    `bid`           DECIMAL(12,4) NOT NULL DEFAULT 0.0000 COMMENT '出价',
    `p_ctr`         DOUBLE                 DEFAULT 0.0 COMMENT '预估点击率',
    `status`        TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待审核 1-投放中 2-暂停 3-结束',
    `start_time`    DATETIME               DEFAULT NULL COMMENT '投放开始时间',
    `end_time`      DATETIME               DEFAULT NULL COMMENT '投放结束时间',
    `extra`         TEXT                    COMMENT 'JSON: 扩展字段（日预算、优先级、投放策略等）',
    `deleted`       TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_product_id` (`product_id`),
    KEY `idx_slot_id` (`slot_id`),
    KEY `idx_status` (`status`),
    KEY `idx_bid` (`bid`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广告表';


-- ============================================================
-- 7. 广告位表
-- ============================================================
DROP TABLE IF EXISTS `sgt_ad_slot`;
CREATE TABLE `sgt_ad_slot` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `slot_code`     VARCHAR(64)  NOT NULL COMMENT '广告位编码: home_banner / search_list_3 / detail_bottom',
    `slot_name`     VARCHAR(128) NOT NULL COMMENT '广告位名称',
    `page_type`     VARCHAR(32)           DEFAULT NULL COMMENT '所属页面：home / search / product',
    `position`      INT                   DEFAULT 0 COMMENT '排序位置',
    `max_count`     INT          NOT NULL DEFAULT 1 COMMENT '最多展示广告数',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_slot_code` (`slot_code`),
    KEY `idx_page_type` (`page_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广告位表';


-- ============================================================
-- 8. 用户行为表
-- ============================================================
DROP TABLE IF EXISTS `sgt_user_behavior`;
CREATE TABLE `sgt_user_behavior` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT                DEFAULT NULL COMMENT '用户 ID',
    `item_id`       BIGINT                DEFAULT NULL COMMENT '物品 ID',
    `behavior_type` TINYINT      NOT NULL COMMENT '行为类型: 1-曝光 2-点击 3-收藏 4-加购 5-购买',
    `page_type`     VARCHAR(32)           DEFAULT NULL COMMENT '页面类型：home / search / product',
    `session_id`    VARCHAR(64)           DEFAULT NULL COMMENT '会话标识',
    `extra`         TEXT                  COMMENT 'JSON: 扩展字段（停留时长、滚动深度等）',
    `timestamp`     DATETIME     NOT NULL COMMENT '行为发生时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_item_id` (`item_id`),
    KEY `idx_behavior_type` (`behavior_type`),
    KEY `idx_timestamp` (`timestamp`),
    KEY `idx_user_behavior` (`user_id`, `behavior_type`, `timestamp`),
    KEY `idx_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户行为表';


-- ============================================================
-- 9. 用户画像表
-- ============================================================
DROP TABLE IF EXISTS `sgt_user_profile`;
CREATE TABLE `sgt_user_profile` (
    `id`                  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`             BIGINT       NOT NULL COMMENT '用户 ID',
    `tag_vector`          TEXT                  COMMENT 'JSON: 标签向量 {"category_电子":0.8, "brand_Apple":0.6}',
    `prefer_categories`   TEXT                  COMMENT 'JSON: 偏好类目 TOP5',
    `category_preference` TEXT                  COMMENT 'JSON: 类目偏好权重',
    `brand_preference`    TEXT                  COMMENT 'JSON: 品牌偏好权重',
    `avg_price`           DOUBLE               DEFAULT 0.0 COMMENT '平均消费价格',
    `behavior_count`      INT                  DEFAULT 0 COMMENT '行为总次数',
    `last_active_time`    DATETIME             DEFAULT NULL COMMENT '最近活跃时间',
    `create_time`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    KEY `idx_avg_price` (`avg_price`),
    KEY `idx_last_active` (`last_active_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户画像表';


-- ============================================================
-- 10. 搜索日志表
-- ============================================================
DROP TABLE IF EXISTS `sgt_search_log`;
CREATE TABLE `sgt_search_log` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT       NOT NULL DEFAULT 0 COMMENT '用户 ID（未登录为 0）',
    `keyword`       VARCHAR(256) NOT NULL COMMENT '搜索关键词',
    `result_count`  INT                   DEFAULT 0 COMMENT '搜索结果数',
    `cost_ms`       BIGINT                DEFAULT 0 COMMENT '搜索耗时 ms',
    `source_page`   VARCHAR(32)           DEFAULT NULL COMMENT '页面来源：home / search / product',
    `has_click`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否有点击结果: 0-否 1-是',
    `client_ip`     VARCHAR(64)           DEFAULT NULL COMMENT '用户 IP',
    `session_id`    VARCHAR(64)           DEFAULT NULL COMMENT '用户设备标识',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_keyword` (`keyword`(64)),
    KEY `idx_create_time` (`create_time`),
    KEY `idx_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='搜索日志表';


-- ============================================================
-- 11. A/B 测试表
-- ============================================================
DROP TABLE IF EXISTS `sgt_ab_test`;
CREATE TABLE `sgt_ab_test` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`           VARCHAR(128) NOT NULL COMMENT '测试名称',
    `description`    VARCHAR(512)          DEFAULT NULL COMMENT '测试描述',
    `scene`          VARCHAR(64)  NOT NULL COMMENT '实验场景: search_rank / ad_sort / recommend_algo 等',
    `groups`         JSON                  COMMENT 'JSON: 实验组配置',
    `status`         TINYINT      NOT NULL DEFAULT 0 COMMENT '0-未开始 1-进行中 2-已结束',
    `traffic_split`  JSON                  COMMENT 'JSON: 流量分配比例',
    `start_time`     DATETIME              DEFAULT NULL COMMENT '开始时间',
    `end_time`       DATETIME              DEFAULT NULL COMMENT '结束时间',
    `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_scene` (`scene`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='A/B测试表';


-- ============================================================
-- 初始化数据：广告位（便于开发测试）
-- ============================================================
INSERT INTO `sgt_ad_slot` (`slot_code`, `slot_name`, `page_type`, `position`, `max_count`) VALUES
('home_banner',    '首页轮播广告', 'home',    1, 3),
('search_list_3',  '搜索列表第3位', 'search',  3, 1),
('search_list_8',  '搜索列表第8位', 'search',  8, 1),
('detail_bottom',  '详情页底部',   'product',  1, 1),
('detail_sidebar', '详情页侧边栏', 'product',  2, 2);
