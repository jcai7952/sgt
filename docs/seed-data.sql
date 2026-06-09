-- ============================================================
-- 搜广推系统 - 种子数据
-- ============================================================

USE sgt_db;

-- ============================================================
-- 1. 广告位配置（先插，广告表依赖 slot_id）
-- ============================================================
INSERT INTO sgt_ad_slot (slot_code, slot_name, page_type, position, max_count) VALUES
('home_banner',    '首页顶部轮播', 'home',    1, 3),
('home_list_3',    '首页信息流第3位', 'home',    3, 1),
('search_list_3',  '搜索结果第3位',  'search',  3, 1),
('search_list_7',  '搜索结果第7位',  'search',  7, 1),
('detail_bottom',   '商品详情页底部', 'detail',  99, 2),
('recommend_mix',  '推荐位混合插入', 'recommend', 0, 2);

-- ============================================================
-- 2. 商品数据（50 条，覆盖 5 个类目）
-- ============================================================
INSERT INTO sgt_product (name, description, price, category, brand, tags, image_url, stock, sales, rating, deleted) VALUES

-- 家具（10 条）
('北欧实木书桌','环保实木，简约设计，适合小户型书房', 899.00, '家具', '宜家', '书桌,实木,北欧',  'https://picsum.photos/seed/desk1/400/400', 200, 520, 4.7, 0),
('人体工学椅','可调节腰托，透气网布，久坐不累', 1299.00, '家具', '保友', '椅子,工学椅,办公', 'https://picsum.photos/seed/chair1/400/400', 150, 310, 4.8, 0),
('日式折叠餐桌','小户型神器，可折叠收纳，白色岩板', 1599.00, '家具', '无印良品', '餐桌,折叠,小户型', 'https://picsum.photos/seed/table1/400/400', 80, 180, 4.6, 0),
('乳胶弹簧床垫','独立袋装弹簧+天然乳胶，护脊深睡', 2999.00, '家具', '喜临门', '床垫,乳胶,护脊', 'https://picsum.photos/seed/mattress1/400/400', 60, 420, 4.9, 0),
('布艺懒人沙发','可拆洗面料，人体工学设计，多色可选', 699.00,  '家具', '网易严选', '沙发,懒人沙发,布艺', 'https://picsum.photos/seed/sofa1/400/400', 300, 890, 4.5, 0),
('实木床头柜','北欧风简约收纳柜，环保水性漆', 459.00,  '家具', '宜家', '床头柜,收纳,实木', 'https://picsum.photos/seed/bedside1/400/400', 250, 360, 4.4, 0),
('电动升降桌','双电机静音升降，记忆高度，办公学习', 2499.00, '家具', '乐歌', '升降桌,电动,办公', 'https://picsum.photos/seed/desk2/400/400', 100, 270, 4.7, 0),
('儿童学习桌椅','可调节高度，护眼台灯一体，环保板材', 1899.00, '家具', '康朴乐', '儿童家具,学习桌,可调节', 'https://picsum.photos/seed/desk3/400/400', 70, 150, 4.6, 0),
('藤编收纳柜','手工藤编+实木框架，客厅卧室通用', 359.00,  '家具', '造作', '收纳,藤编,简约', 'https://picsum.photos/seed/cabinet1/400/400', 180, 410, 4.3, 0),
('记忆棉坐垫','慢回弹记忆棉，透气外套可拆洗', 89.00,   '家具', '网易严选', '坐垫,记忆棉,办公室', 'https://picsum.photos/seed/cushion1/400/400', 500, 1200, 4.2, 0),

-- 数码（10 条）
('iPhone 16 Pro','A18 Pro芯片，钛金属机身，4800万主摄', 8999.00, '数码', 'Apple', '手机,苹果,5G', 'https://picsum.photos/seed/iphone16/400/400', 500, 2100, 4.8, 0),
('MacBook Air M4','M4芯片，13英寸，18小时续航', 9499.00, '数码', 'Apple', '笔记本,苹果,M4', 'https://picsum.photos/seed/macbookair/400/400', 300, 980, 4.9, 0),
('AirPods Pro 3','自适应降噪，个性化空间音频', 1899.00, '数码', 'Apple', '耳机,无线,降噪', 'https://picsum.photos/seed/airpods3/400/400', 400, 3200, 4.7, 0),
('华为 Mate 70','麒麟芯片回归，卫星通信，XMAGE影像', 6999.00, '数码', '华为', '手机,华为,卫星通信', 'https://picsum.photos/seed/mate70/400/400', 200, 1500, 4.8, 0),
('iPad Pro M4','OLED屏幕，M4芯片，支持Apple Pencil Pro', 8999.00, '数码', 'Apple', '平板,ipad,oled', 'https://picsum.photos/seed/ipadprom4/400/400', 150, 760, 4.9, 0),
('Sony WH-1000XM6','旗舰降噪耳机，LDAC无损，60h续航', 2499.00, '数码', 'Sony', '耳机,降噪,无线', 'https://picsum.photos/seed/sonyxm6/400/400', 200, 1800, 4.8, 0),
('Switch 2 主机','4K输出，磁吸手柄，向下兼容', 2599.00, '数码', 'Nintendo', '游戏机,switch,掌机', 'https://picsum.photos/seed/switch2/400/400', 100, 500, 4.7, 0),
('小米 15 Ultra','骁龙8 Gen4，徕卡影像，120W快充', 5499.00, '数码', '小米', '手机,小米,徕卡', 'https://picsum.photos/seed/mi15u/400/400', 300, 1200, 4.6, 0),
('DJI Mini 5 Pro','249g无惊喜，全向避障，4K/120fps', 4788.00, '数码', 'DJI', '无人机,航拍,便携', 'https://picsum.photos/seed/djimini5/400/400', 80, 350, 4.8, 0),
('Kindle Scribe 2','10.2英寸，手写笔记，300ppi', 2999.00, '数码', 'Amazon', '电子书,手写,大屏', 'https://picsum.photos/seed/kindlesc2/400/400', 120, 280, 4.5, 0),

-- 电器（10 条）
('戴森 V20 吸尘器','激光探测灰尘，240AW吸力，70分钟续航', 4990.00, '电器', '戴森', '吸尘器,戴森,无线', 'https://picsum.photos/seed/dysonv20/400/400', 150, 620, 4.7, 0),
('石崎 HH-GL10','日系大马力，静音破壁，一键自清洁', 899.00,  '电器', '石崎', '破壁机,静音,料理', 'https://picsum.photos/seed/blender1/400/400', 400, 2100, 4.6, 0),
('美的 1.5匹变频空调','一级能效，自清洁，WiFi控制', 3299.00, '电器', '美的', '空调,变频,一级能效', 'https://picsum.photos/seed/mideaac/400/400', 200, 890, 4.5, 0),
('石头 G30 EDGE','AI识物避障，自清洁基站，Hot&Wet双刷', 5999.00, '电器', '石头', '扫地机器人,自清洁,AI', 'https://picsum.photos/seed/roborockg30/400/400', 100, 540, 4.8, 0),
('松下 NX90 洗衣机','洗烘一体，热泵烘干，泡沫净技术', 8999.00, '电器', '松下', '洗衣机,洗烘一体,热泵', 'https://picsum.photos/seed/washer1/400/400', 60, 230, 4.7, 0),
('飞利浦 7系剃须刀','三刀头，全身水洗，快充1小时', 899.00,  '电器', '飞利浦', '剃须刀,电动,男士', 'https://picsum.photos/seed/philips1/400/400', 600, 3100, 4.4, 0),
('Bose 家庭影院','5.1声道，无线低音炮，语音控制', 6999.00, '电器', 'Bose', '音响,家庭影院,蓝牙', 'https://picsum.photos/seed/bose1/400/400', 50, 120, 4.9, 0),
('小米 Air Purifier 5','HEPA 14级，PM2.5/甲醛双数显', 2499.00, '电器', '小米', '空气净化器,除甲醛,智能', 'https://picsum.photos/seed/xiaomipuri/400/400', 300, 1600, 4.6, 0),
('德龙 ECAM23.260','全自动咖啡机，13档研磨，一键卡布奇诺', 8999.00, '电器', '德龙', '咖啡机,全自动,意式', 'https://picsum.photos/seed/delonghi1/400/400', 40, 95, 4.8, 0),
('LG C5 OLED电视','77英寸，144Hz，webOS，Dolby Vision', 19999.00, '电器', 'LG', '电视,OLED,77寸', 'https://picsum.photos/seed/lgtvc5/400/400', 30, 88, 4.9, 0),

-- 食品（10 条）
('三顿半 数字系列','超即溶精品咖啡，冷水即溶，24颗装', 189.00,  '食品', '三顿半', '咖啡,即溶,精品', 'https://picsum.photos/seed/sandunban/400/400', 2000, 5200, 4.6, 0),
('元气森林 苏打气泡水','0糖0脂0卡，白桃味，480ml×15瓶', 69.90,   '食品', '元气森林', '气泡水,0糖,白桃', 'https://picsum.photos/seed/genqi1/400/400', 5000, 12000, 4.3, 0),
('良品铺子 每日坚果','核桃+腰果+榛子+蔓越莓，30包/箱', 99.00,   '食品', '良品铺子', '坚果,健康,零食', 'https://picsum.photos/seed/nuts1/400/400', 3000, 8900, 4.5, 0),
('钟薛高 丝绒椰子','生牛乳+椰子水，0添加白砂糖，6支装', 168.00,  '食品', '钟薛高', '冰淇淋,椰子,生牛乳', 'https://picsum.photos/seed/zhongxue/400/400', 1500, 6800, 4.4, 0),
('海底捞 自热火锅','麻辣牛肉味，15分钟自热，整锅310g', 49.90,   '食品', '海底捞', '自热火锅,方便,麻辣', 'https://picsum.photos/seed/haidilao/400/400', 4000, 15000, 4.2, 0),
('湾仔码头 水饺','猪肉白菜，3斤装，手工包制', 89.90,   '食品', '湾仔码头', '水饺,速冻,猪肉白菜', 'https://picsum.photos/seed/wanzai1/400/400', 2500, 7200, 4.6, 0),
('蒙牛 特仑苏','有机梦幻盖，250ml×12盒，3.8g蛋白', 79.90,   '食品', '蒙牛', '牛奶,有机,特仑苏', 'https://picsum.photos/seed/terunsu/400/400', 6000, 18000, 4.5, 0),
('三只松鼠 夏威夷果','现烤原味，400g罐装，开口器赠送', 49.90,   '食品', '三只松鼠', '坚果,夏威夷果,零食', 'https://picsum.photos/seed/squirrel1/400/400', 5000, 11000, 4.3, 0),
('五芳斋 粽子礼盒','鲜肉粽+豆沙粽+蛋黄粽，12只装', 128.00,  '食品', '五芳斋', '粽子,礼盒,端午', 'https://picsum.photos/seed/wufangzhai/400/400', 800, 3400, 4.7, 0),
('喜茶 多肉葡萄','真实葡萄果肉，NFC葡萄汁，480ml×15瓶', 99.00,  '食品', '喜茶', '果茶,葡萄,瓶装', 'https://picsum.photos/seed/xicha1/400/400', 3000, 9500, 4.4, 0),

-- 厨具（10 条）
('双立人 铸铁锅','珐琅涂层，均匀导热，3.5L家用尺寸', 1299.00, '厨具', '双立人', '铸铁锅,珐琅,炖锅', 'https://picsum.photos/seed/zwillig1/400/400', 200, 780, 4.7, 0),
('WMF 不粘炒锅','钛金涂层，无PFOA，适用电磁炉', 899.00,  '厨具', 'WMF', '炒锅,不粘,钛金', 'https://picsum.photos/seed/wmf1/400/400', 300, 520, 4.5, 0),
('三叉 厨师刀','高碳不锈钢，40°精准开刃，20cm', 1599.00, '厨具', '三叉', '厨师刀,德系,高碳钢', 'https://picsum.photos/seed/trident1/400/400', 100, 350, 4.8, 0),
('新干线 保温饭盒','316不锈钢，三层2.5L，15h保温', 259.00,  '厨具', '新干线', '饭盒,保温,316钢', 'https://picsum.photos/seed/bentobox1/400/400', 800, 2100, 4.4, 0),
('凯伍德 厨师机','1200W，6.7L大容量，和面打蛋揉面', 3999.00, '厨具', '凯伍德', '厨师机,和面,大容量', 'https://picsum.photos/seed/kenwood1/400/400', 50, 180, 4.6, 0),
('乐扣 保鲜盒套装','玻璃材质，密封圈防漏，6件套', 199.00,  '厨具', '乐扣乐扣', '保鲜盒,玻璃,套装', 'https://picsum.photos/seed/locknlock1/400/400', 1500, 6800, 4.3, 0),
('摩飞 多功能料理锅','烤涮蒸煮一体，5档调温，分离式烤盘', 599.00,  '厨具', '摩飞', '料理锅,多功能,烤盘', 'https://picsum.photos/seed/morphy1/400/400', 400, 1200, 4.5, 0),
('苏泊尔 电饭煲','IH电磁加热，4L，智能预约定时', 699.00,  '厨具', '苏泊尔', '电饭煲,IH,4L', 'https://picsum.photos/seed/supor1/400/400', 500, 3200, 4.6, 0),
('拜格 切菜板','小麦秸秆+PP双面，防霉抗菌，可挂墙', 59.90,   '厨具', '拜格', '菜板,双面,防霉', 'https://picsum.photos/seed/cuttingboard1/400/400', 2000, 5600, 4.2, 0),
('德玛仕 商用破壁机','3.5L大容量，2200W，冷热双打', 1899.00, '厨具', '德玛仕', '破壁机,商用,大容量', 'https://picsum.photos/seed/demashi1/400/400', 80, 220, 4.7, 0);

-- ============================================================
-- 3. 广告数据（关联商品和广告位）
-- ============================================================
INSERT INTO sgt_ad (product_id, slot_id, title, image_url, target_url, bid, status, start_time, end_time, deleted) VALUES
-- 首页轮播广告（slot_id=1）
(1,  1, '北欧书桌 限时8折','https://picsum.photos/seed/ad1/1200/400', 'http://localhost:5174/product/1',  500.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 0),
(11, 1, 'iPhone 16 Pro 24期免息','https://picsum.photos/seed/ad2/1200/400', 'http://localhost:5174/product/11', 800.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 0),
(21, 1, '戴森 V20 新品首发','https://picsum.photos/seed/ad3/1200/400', 'http://localhost:5174/product/21', 600.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 30 DAY), 0),

-- 搜索结果第3位插入广告（slot_id=3）
(12, 3, 'MacBook Air M4 教育优惠','https://picsum.photos/seed/ad4/400/400', 'http://localhost:5174/product/12', 300.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 20 DAY), 0),
(2,  3, '人体工学椅 满减优惠','https://picsum.photos/seed/ad5/400/400', 'http://localhost:5174/product/2',  200.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 20 DAY), 0),

-- 搜索结果第7位插入广告（slot_id=4）
(22, 4, '石崎破壁机 夏日特惠','https://picsum.photos/seed/ad6/400/400', 'http://localhost:5174/product/22', 150.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 15 DAY), 0),
(31, 4, '三顿半咖啡 第2件半价','https://picsum.photos/seed/ad7/400/400', 'http://localhost:5174/product/31', 100.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 15 DAY), 0),

-- 商品详情页底部广告（slot_id=5）
(41, 5, '双立人铸铁锅 德国工艺','https://picsum.photos/seed/ad8/400/400', 'http://localhost:5174/product/41', 250.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 25 DAY), 0),
(3,  5, '折叠餐桌 包邮到家','https://picsum.photos/seed/ad9/400/400', 'http://localhost:5174/product/3',  180.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 25 DAY), 0),

-- 推荐位广告（slot_id=6）
(13, 6, 'AirPods Pro 3 限时抢','https://picsum.photos/seed/ad10/400/400','http://localhost:5174/product/13', 350.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 10 DAY), 0),
(23, 6, '美的空调 以旧换新','https://picsum.photos/seed/ad11/400/400', 'http://localhost:5174/product/23', 280.00, 1, NOW(), DATE_ADD(NOW(), INTERVAL 10 DAY), 0);

-- ============================================================
-- 4. A/B 测试示例数据
-- ============================================================
INSERT INTO sgt_ab_test (name, description, scene, `groups`, status, start_time, end_time, traffic_split) VALUES
('搜索排序算法对比', '对比 TF-IDF 排序 vs BM25 排序的搜索效果', 'search_rank',
 '[{"name":"control","algo":"tfidf","weight":0.5},{"name":"treatment","algo":"bm25","weight":0.5}]',
 1, NOW(), DATE_ADD(NOW(), INTERVAL 14 DAY), '{"control":50,"treatment":50}'),

('广告CTR预估模型', '对比 LR 模型 vs 随机基准的 eCPM 收益', 'ad_ctr',
 '[{"name":"control","model":"random","weight":0.5},{"name":"treatment","model":"lr","weight":0.5}]',
 1, NOW(), DATE_ADD(NOW(), INTERVAL 14 DAY), '{"control":50,"treatment":50}'),

('推荐算法策略', '对比协同过滤 vs 热销推荐的点击率', 'recommend_algo',
 '[{"name":"control","algo":"popular","weight":0.5},{"name":"treatment","algo":"cf","weight":0.5}]',
 0, NULL, NULL, '{"control":50,"treatment":50}');
