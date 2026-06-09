-- =============================================
-- 搜广推项目(SGT) 数据库初始化脚本
-- =============================================

CREATE DATABASE IF NOT EXISTS sgt_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;
USE sgt_db;

-- ---------------------------------------------
-- 商品表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_product;
CREATE TABLE sgt_product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL COMMENT '商品名称',
    description TEXT COMMENT '商品描述',
    price DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '价格',
    category VARCHAR(100) COMMENT '类目',
    image_url VARCHAR(500) COMMENT '主图URL',
    stock INT DEFAULT 0 COMMENT '库存',
    sales INT DEFAULT 0 COMMENT '销量',
    rating DOUBLE DEFAULT 0 COMMENT '评分',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0 COMMENT '逻辑删除 0-否 1-是',
    INDEX idx_category (category),
    INDEX idx_price (price)
) ENGINE=InnoDB COMMENT='商品表';

-- ---------------------------------------------
-- 广告位表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_ad_slot;
CREATE TABLE sgt_ad_slot (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slot_code VARCHAR(50) NOT NULL COMMENT '广告位编码',
    slot_name VARCHAR(100) NOT NULL COMMENT '广告位名称',
    page_type VARCHAR(50) COMMENT '页面类型: home/search/detail',
    position INT DEFAULT 0 COMMENT '排序位置',
    max_count INT DEFAULT 1 COMMENT '最大展示数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_slot_code (slot_code)
) ENGINE=InnoDB COMMENT='广告位表';

-- ---------------------------------------------
-- 广告表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_ad;
CREATE TABLE sgt_ad (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT COMMENT '关联商品ID',
    slot_id BIGINT COMMENT '广告位ID',
    title VARCHAR(200) NOT NULL COMMENT '广告标题',
    image_url VARCHAR(500) COMMENT '广告图片',
    target_url VARCHAR(500) COMMENT '落地页URL',
    bid DECIMAL(10,4) NOT NULL DEFAULT 0 COMMENT '出价(元/千次)',
    p_ctr DOUBLE DEFAULT 0 COMMENT '预估CTR',
    status TINYINT DEFAULT 0 COMMENT '0-待审核 1-投放中 2-暂停 3-结束',
    start_time DATETIME,
    end_time DATETIME,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_slot_id (slot_id),
    INDEX idx_status (status),
    INDEX idx_product_id (product_id)
) ENGINE=InnoDB COMMENT='广告表';

-- ---------------------------------------------
-- 用户行为表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_user_behavior;
CREATE TABLE sgt_user_behavior (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    item_id BIGINT NOT NULL COMMENT '物品ID',
    behavior_type TINYINT NOT NULL COMMENT '1-曝光 2-点击 3-收藏 4-加购 5-购买',
    page_type VARCHAR(50) COMMENT '页面类型',
    session_id VARCHAR(100) COMMENT '会话ID',
    extra JSON COMMENT '扩展字段',
    `timestamp` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '行为时间',
    INDEX idx_user_id (user_id),
    INDEX idx_item_id (item_id),
    INDEX idx_behavior_type (behavior_type),
    INDEX idx_timestamp (`timestamp`)
) ENGINE=InnoDB COMMENT='用户行为表';

-- ---------------------------------------------
-- 用户画像表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_user_profile;
CREATE TABLE sgt_user_profile (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    tag_vector JSON COMMENT '标签向量',
    prefer_categories JSON COMMENT '偏好类目',
    last_active_time DATETIME COMMENT '最近活跃时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_user_id (user_id)
) ENGINE=InnoDB COMMENT='用户画像表';

-- ---------------------------------------------
-- A/B测试表
-- ---------------------------------------------
DROP TABLE IF EXISTS sgt_ab_test;
CREATE TABLE sgt_ab_test (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL COMMENT '实验名称',
    description VARCHAR(500) COMMENT '实验描述',
    scene VARCHAR(50) NOT NULL COMMENT '实验场景',
    `groups` JSON COMMENT '实验组配置',
    status TINYINT DEFAULT 0 COMMENT '0-未开始 1-进行中 2-已结束',
    start_time DATETIME,
    end_time DATETIME,
    traffic_split JSON COMMENT '流量分配',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_scene (scene),
    INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='A/B测试表';

-- ---------------------------------------------
-- 插入示例数据
-- ---------------------------------------------

-- 广告位
INSERT INTO sgt_ad_slot (slot_code, slot_name, page_type, position, max_count) VALUES
('home_banner', '首页轮播', 'home', 1, 5),
('search_list_3', '搜索列表第3位', 'search', 3, 1),
('search_list_7', '搜索列表第7位', 'search', 7, 1),
('detail_bottom', '详情页底部', 'detail', 99, 1);

-- 示例商品 (30条)
INSERT INTO sgt_product (name, description, price, category, image_url, stock, sales, rating) VALUES
('北欧简约布艺沙发', '三人位, 浅灰色, 高密度海绵填充', 2999.00, '家具', 'https://images.unsplash.com/photo-1555041469-a586c61ea9bc?w=600', 50, 1280, 4.7),
('极简落地灯', '可调光色温, 铁艺灯杆, 暖白双色', 399.00, '灯具', 'https://images.unsplash.com/photo-1507473885765-e6ed057ab6fe?w=600', 200, 890, 4.5),
('智能音箱 Pro', 'AI语音助手, Hi-Fi音质, 全屋智能联动', 899.00, '数码', 'https://images.unsplash.com/photo-1589003077984-894e133dabab?w=600', 300, 3560, 4.8),
('真皮工装靴', '头层牛皮, 固特异工艺, 经典复古', 599.00, '鞋靴', 'https://images.unsplash.com/photo-1608256246200-53e635b5b65f?w=600', 150, 670, 4.3),
('有机绿茶礼盒装', '明前采摘, 250g*2罐, 送礼佳品', 268.00, '食品', 'https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=600', 500, 2300, 4.9),
('机械键盘 Cherry轴', '87键紧凑布局, RGB背光, PBT键帽', 459.00, '数码', 'https://images.unsplash.com/photo-1618384887929-16ec33fab9ef?w=600', 80, 1560, 4.6),
('瑜伽垫 TPE加厚', '6mm, 双面防滑, 环保无味, 含背包', 129.00, '运动', 'https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=600', 1000, 5600, 4.4),
('设计师款保温杯', '316不锈钢, 500ml, 12小时保温', 199.00, '日用', 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=600', 350, 4200, 4.7),
('无线降噪耳机', '主动降噪, 35小时续航, 蓝牙5.3', 799.00, '数码', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600', 120, 2100, 4.6),
('日式实木餐桌', '1.4m*0.8m, 白橡木, 北欧风格', 1899.00, '家具', 'https://images.unsplash.com/photo-1556909114-f6e7adca0ab6?w=600', 40, 340, 4.8),
('纯棉四件套', '60支长绒棉, 双面设计, 多色可选', 349.00, '家纺', 'https://images.unsplash.com/photo-1631049307264-da0ec9d70304?w=600', 200, 7800, 4.5),
('多功能料理锅', '1400W大功率, 煎烤涮焖一锅搞定', 399.00, '厨具', 'https://images.unsplash.com/photo-1556909114-f6e7adca0ab6?w=600', 180, 1900, 4.3),
('登山背包 50L', '防水面料, 人体工学背负, 多口袋设计', 329.00, '运动', 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=600', 90, 780, 4.6),
('天然乳胶枕头', '人体工学曲线, 透气蜂窝结构, 60*40cm', 259.00, '家纺', 'https://images.unsplash.com/photo-1631049307264-da0ec9d70304?w=600', 300, 3400, 4.4),
('便携投影仪', '1080P, 自动对焦, 梯形校正, 内置电池', 1599.00, '数码', 'https://images.unsplash.com/photo-1626379953822-baec19c3accd?w=600', 50, 1200, 4.7),
('防晒衣 UPF50+', '轻薄透气, 可收纳, 男女同款', 189.00, '服饰', 'https://images.unsplash.com/photo-1556821840-3a63f95609a7?w=600', 500, 8900, 4.2),
('电饭煲 IH电磁', '3L, 球釜内胆, 24H预约', 499.00, '厨具', 'https://images.unsplash.com/photo-1584990347449-a6f0c3bc2b5d?w=600', 160, 2900, 4.5),
('折叠跑步机', '静音马达, APP智控, 免安装折叠设计', 2999.00, '运动', 'https://images.unsplash.com/photo-1576678927484-cc907957088c?w=600', 30, 450, 4.4),
('男士石英手表', '进口机芯, 蓝宝石玻璃, 真皮表带', 1280.00, '配饰', 'https://images.unsplash.com/photo-1524592094714-0f0654e20314?w=600', 70, 560, 4.7),
('猫粮 全价成猫', '6kg, 鸡肉配方, 无谷低敏', 298.00, '宠物', 'https://images.unsplash.com/photo-1568640347023-a616a30bc3bd?w=600', 400, 12000, 4.9),
('空气炸锅', '5.5L大容量, 360度热风循环, 无油烹饪', 349.00, '厨具', 'https://images.unsplash.com/photo-1585515320310-259814833e62?w=600', 220, 5600, 4.6),
('电竞椅 人体工学', '4D扶手, 165度后仰, 透气网布', 1699.00, '家具', 'https://images.unsplash.com/photo-1598550476439-6847785fcea6?w=600', 60, 890, 4.5),
('平板电脑 11寸', '2K屏, 8核处理器, 8+128G, 学习办公', 2499.00, '数码', 'https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=600', 100, 1800, 4.6),
('电动牙刷', '磁悬浮马达, 5种模式, IPX7防水', 259.00, '个护', 'https://images.unsplash.com/photo-1559650656-5d1d361ad10e?w=600', 400, 7800, 4.3),
('露营帐篷 3-4人', '双层防风, 速开设计, 含防潮垫', 459.00, '运动', 'https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?w=600', 80, 1200, 4.4),
('智能门锁', '指纹/密码/APP/NFC, C级锁芯, 猫眼大屏', 1399.00, '家装', 'https://images.unsplash.com/photo-1558002038-1055e2dae2d7?w=600', 100, 670, 4.7),
('儿童积木 500粒', '大颗粒, 安全材质, 收纳盒装', 159.00, '玩具', 'https://images.unsplash.com/photo-1587654780291-39c9404d746b?w=600', 300, 4500, 4.8),
('咖啡机 半自动', '15Bar萃取, 蒸汽打奶, 1.2L水箱', 899.00, '厨具', 'https://images.unsplash.com/photo-1518785605119-2c0b19c9b68a?w=600', 100, 1400, 4.5),
('行李箱 24寸', 'PC材质, 静音万向轮, TSA海关锁', 399.00, '旅行', 'https://images.unsplash.com/photo-1553531384-cc64ac80f931?w=600', 200, 2300, 4.4),
('香薰蜡烛礼盒', '大豆蜡, 6种香味, 无烟无铅, 送礼', 168.00, '日用', 'https://images.unsplash.com/photo-1602173574767-37ac01994b2a?w=600', 400, 3400, 4.6);

-- 示例用户画像 (10个用户)
INSERT INTO sgt_user_profile (user_id, tag_vector, prefer_categories, last_active_time) VALUES
(1001, '{"price_sensitive":0.3,"brand_loyalty":0.6,"category_digital":0.8}', '["数码","厨具","日用"]', NOW()),
(1002, '{"price_sensitive":0.7,"brand_loyalty":0.2,"category_furniture":0.9}', '["家具","家纺","家装"]', NOW()),
(1003, '{"price_sensitive":0.4,"brand_loyalty":0.5,"category_sports":0.7}', '["运动","服饰","鞋靴"]', NOW()),
(1004, '{"price_sensitive":0.2,"brand_loyalty":0.9,"category_digital":0.6}', '["数码","个护","配饰"]', NOW()),
(1005, '{"price_sensitive":0.6,"brand_loyalty":0.3,"category_food":0.8}', '["食品","厨具","日用"]', NOW()),
(1006, '{"price_sensitive":0.5,"brand_loyalty":0.4,"category_pet":0.9}', '["宠物","食品","玩具"]', NOW()),
(1007, '{"price_sensitive":0.8,"brand_loyalty":0.1,"category_travel":0.7}', '["旅行","运动","服饰"]', NOW()),
(1008, '{"price_sensitive":0.3,"brand_loyalty":0.7,"category_home":0.8}', '["家装","家具","灯具"]', NOW()),
(1009, '{"price_sensitive":0.4,"brand_loyalty":0.6,"category_digital":0.7}', '["数码","厨具","玩具"]', NOW()),
(1010, '{"price_sensitive":0.5,"brand_loyalty":0.5,"category_fashion":0.8}', '["配饰","鞋靴","服饰"]', NOW());

-- 示例广告
INSERT INTO sgt_ad (product_id, slot_id, title, image_url, target_url, bid, p_ctr, status, start_time, end_time) VALUES
(1, 1, '北欧沙发爆款直降', 'https://images.unsplash.com/photo-1555041469-a586c61ea9bc?w=600', '/product/1', 50.0000, 0.035, 1, '2025-01-01', '2026-12-31'),
(3, 1, '智能音箱新品首发', 'https://images.unsplash.com/photo-1589003077984-894e133dabab?w=600', '/product/3', 45.0000, 0.042, 1, '2025-01-01', '2026-12-31'),
(9, 2, '降噪耳机限时特惠', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600', '/product/9', 30.0000, 0.028, 1, '2025-01-01', '2026-12-31'),
(6, 3, '机械键盘满减', 'https://images.unsplash.com/photo-1618384887929-16ec33fab9ef?w=600', '/product/6', 25.0000, 0.031, 1, '2025-01-01', '2026-12-31'),
(15, 4, '便携投影仪旗舰', 'https://images.unsplash.com/photo-1626379953822-baec19c3accd?w=600', '/product/15', 40.0000, 0.026, 1, '2025-01-01', '2026-12-31');
