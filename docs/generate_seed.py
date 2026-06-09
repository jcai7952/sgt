#!/usr/bin/env python3
"""生成搜广推项目大容量种子数据 SQL"""

import random
import json

random.seed(42)

# ========== 配置 ==========
CATEGORIES = ["家具", "数码", "电器", "食品", "厨具"]
PRODUCTS_PER_CATEGORY = 400  # 每类目 400 条 → 总计 2000
TOTAL_PRODUCTS = 2000
TOTAL_ADS = 24

# ========== 品牌池 ==========
BRANDS_BY_CATEGORY = {
    "家具": ["宜家", "无印良品", "保友", "喜临门", "网易严选", "乐歌", "康朴乐", "造作", "全友", "林氏木业", "曲美", "源氏木语", "芝华仕", "慕思", "顾家家居", "左右", "联邦", "红苹果", "健威", "迪欧"],
    "数码": ["Apple", "华为", "小米", "Sony", "DJI", "Nintendo", "Amazon", "三星", "OPPO", "vivo", "荣耀", "联想", "华硕", "戴尔", "惠普", "佳能", "尼康", "GoPro", "BOSE", "JBL"],
    "电器": ["戴森", "美的", "格力", "石头", "松下", "飞利浦", "Bose", "海尔", "西门子", "博世", "LG", "德龙", "九阳", "苏泊尔", "小熊", "科沃斯", "追觅", "云鲸", "添可", "方太"],
    "食品": ["三顿半", "元气森林", "良品铺子", "钟薛高", "海底捞", "湾仔码头", "蒙牛", "三只松鼠", "五芳斋", "喜茶", "伊利", "康师傅", "百草味", "恰恰", "旺旺", "达利园", "徐福记", "王老吉", "农夫山泉", "乐事"],
    "厨具": ["双立人", "WMF", "三叉", "乐扣乐扣", "凯伍德", "摩飞", "苏泊尔", "拜格", "德玛仕", "新干线", "菲仕乐", "膳魔师", "象印", "虎牌", "康宁", "爱仕达", "卡罗特", "特福", "美的", "九阳"],
}

TAG_POOLS = {
    "家具": ["实木", "北欧", "简约", "小户型", "收纳", "办公", "卧室", "客厅", "轻奢", "现代", "中式", "日式", "工业风", "复古", "环保", "折叠", "可调节", "人体工学", "舒适", "高颜值"],
    "数码": ["5G", "手机", "笔记本", "平板", "耳机", "智能", "无线", "降噪", "便携", "高清", "快充", "长续航", "防水", "游戏", "办公", "学生", "旗舰", "性价比", "新品", "爆款"],
    "电器": ["节能", "智能", "变频", "静音", "大容量", "自清洁", "一级能效", "远控", "定时", "恒温", "除菌", "除螨", "新风", "恒湿", "速热", "速冷", "预约", "触控", "APP智控", "高端"],
    "食品": ["健康", "0糖", "有机", "进口", "零食", "坚果", "礼盒", "速食", "网红", "低脂", "高蛋白", "无添加", "纯天然", "鲜果", "生鲜", "方便", "早餐", "下午茶", "夜宵", "特产"],
    "厨具": ["不粘", "304不锈钢", "316不锈钢", "钛金", "陶瓷", "大容量", "多功能", "套装", "便携", "商用", "家用", "刀具", "锅具", "餐具", "烘焙", "烧烤", "火锅", "蒸煮", "破壁", "研磨"],
}

NAME_PREFIXES = {
    "家具": ["北欧", "日式", "简约", "轻奢", "现代", "中式", "实木", "布艺", "真皮", "铁艺", "大理石", "胡桃木", "白橡木", "樱桃木", "折叠", "可升降", "多功能", "储物", "儿童", "智能"],
    "数码": ["旗舰", "轻薄", "高性能", "专业", "智能", "便携", "全面屏", "4K", "8K", "电竞", "超清", "降噪", "长续航", "快充", "无线", "磁吸", "透明", "概念", "极客", "口袋"],
    "电器": ["变频", "静音", "智能", "大容量", "一级能效", "速热", "除菌", "恒温", "迷你", "便携", "全自动", "多功能", "嵌入式", "壁挂式", "落地式", "桌面", "商用级", "家用", "节能", "高端"],
    "食品": ["有机", "鲜嫩", "香脆", "浓郁", "清爽", "地道", "进口", "手工", "精选", "原味", "麻辣", "酸甜", "香辣", "芝士", "抹茶", "巧克力", "草莓", "芒果", "榴莲", "蜜桃"],
    "厨具": ["德国", "日本", "钛金", "陶瓷", "麦饭石", "珐琅", "304钢", "316钢", "高碳钢", "大马士革", "原木", "竹制", "硅胶", "玻璃", "多功能", "专业", "大师", "轻奢", "极简", "复古"],
}

NAME_NOUNS = {
    "家具": ["沙发", "餐桌", "床", "椅子", "书桌", "衣柜", "茶几", "电视柜", "床头柜", "鞋柜", "梳妆台", "书柜", "餐边柜", "床垫", "榻榻米", "吧台", "餐椅", "懒人沙发", "办公桌", "电竞椅"],
    "数码": ["手机", "笔记本", "平板", "耳机", "手表", "音箱", "相机", "无人机", "游戏机", "阅读器", "投影仪", "显示器", "键盘", "鼠标", "充电宝", "数据线", "硬盘", "路由器", "麦克风", "手写笔"],
    "电器": ["空调", "洗衣机", "冰箱", "吸尘器", "扫地机", "洗碗机", "烤箱", "微波炉", "电饭煲", "破壁机", "咖啡机", "空气炸锅", "净水器", "热水器", "取暖器", "电风扇", "除湿机", "加湿器", "消毒柜", "油烟机"],
    "食品": ["咖啡", "气泡水", "坚果", "冰淇淋", "自热锅", "水饺", "牛奶", "薯片", "饼干", "巧克力", "糖果", "果冻", "肉脯", "海苔", "果干", "代餐", "蛋白棒", "麦片", "茶饮", "果汁"],
    "厨具": ["炒锅", "炖锅", "煎锅", "汤锅", "奶锅", "蒸锅", "刀具", "砧板", "保鲜盒", "料理机", "厨师机", "打蛋器", "量杯", "油壶", "调料瓶", "碗碟", "筷子", "叉勺", "开瓶器", "烘焙模具"],
}

DESC_ADJECTIVES = {
    "家具": ["环保板材", "人体工学设计", "高密度海绵", "实木框架", "承重出色", "简约百搭", "多色可选", "可拆洗", "静音导轨", "柔和灯光"],
    "数码": ["旗舰芯片", "高清大屏", "超长续航", "专业级影像", "AI智能算法", "轻薄机身", "高速传输", "原彩显示", "沉浸音质", "强悍性能"],
    "电器": ["一级能效省电", "APP远程智控", "多重安全防护", "快速制冷/热", "超静音运行", "大容量满足全家", "自清洁免打理", "精准控温", "母婴级材质", "除菌率99.9%"],
    "食品": ["严选原产地", "0添加防腐剂", "独立小包装", "开袋即食", "新鲜现做", "传统工艺", "营养丰富", "口感醇厚", "精美礼盒装", "老少皆宜"],
    "厨具": ["德国工艺精铸", "均匀导热不糊底", "不粘涂层持久", "人体工学手柄", "一体成型坚固", "多层复合底", "适用于所有炉灶", "易清洗一抹即净", "食品级材质", "专业厨房必备"],
}

def generate_price(category):
    """根据类目生成合理价格"""
    ranges = {
        "家具": (50, 5000),
        "数码": (50, 15000),
        "电器": (80, 20000),
        "食品": (5, 300),
        "厨具": (10, 5000),
    }
    lo, hi = ranges[category]
    price = round(random.uniform(lo, hi), 2)
    # 让价格更自然
    if price > 100:
        price = round(price / 10) * 10 + random.choice([-0.01, -0.02, 0, 0.01])  # 如 1999.99
        price = round(price, 2)
    else:
        price = round(price, 2)
    return max(lo, min(price, hi))

def generate_product(cat_idx, prod_idx, start_id):
    cat = CATEGORIES[cat_idx]
    brands = BRANDS_BY_CATEGORY[cat]
    tags_pool = TAG_POOLS[cat]
    prefixes = NAME_PREFIXES[cat]
    nouns = NAME_NOUNS[cat]
    desc_adjs = DESC_ADJECTIVES[cat]

    # 名称
    prefix = random.choice(prefixes)
    noun = random.choice(nouns)
    name = f"{prefix}{noun}" + random.choice(["", " "+random.choice(["Pro","Max","Ultra","Plus","Lite","S","X","Air","Mini","SE"])])

    # 描述
    adj1 = random.choice(desc_adjs)
    adj2 = random.choice(desc_adjs)
    description = f"{adj1}，{adj2}，{random.choice(['品质保证','值得信赖','好评如潮','性价比之选','口碑推荐'])}"

    # 品牌
    brand = random.choice(brands)

    # 标签（2-4个）
    num_tags = random.randint(2, 4)
    tags = ",".join(random.sample(tags_pool, min(num_tags, len(tags_pool))))

    # 价格
    price = generate_price(cat)

    # 图片
    seed_id = start_id + prod_idx
    image_url = f"https://picsum.photos/seed/prod{seed_id}/400/400"

    # 库存/销量/评分
    stock = random.randint(10, 5000)
    sales = random.randint(0, 20000)
    rating = round(random.uniform(3.8, 5.0), 1)

    return (name, description, price, cat, brand, tags, image_url, stock, sales, rating)


# ========== 生成 SQL ==========
lines = []
lines.append("-- ============================================================")
lines.append("-- 搜广推系统 - 大容量种子数据（自动生成）")
lines.append("-- ============================================================")
lines.append("USE sgt_db;")
lines.append("")

# --- 商品数据 ---
start_id = 51  # 现有 50 条，从 51 开始
lines.append("-- ============================================================")
lines.append(f"-- 商品数据（{TOTAL_PRODUCTS} 条，覆盖 5 个类目，每类目 {PRODUCTS_PER_CATEGORY} 条）")
lines.append("-- 批量 INSERT，每批 10 条")
lines.append("-- ============================================================")
lines.append("")

batch_size = 10
prod_idx = 0
products_for_ad = []  # 记录部分商品 ID 用于后续广告

for cat_idx in range(len(CATEGORIES)):
    for p in range(PRODUCTS_PER_CATEGORY):
        if prod_idx % batch_size == 0:
            if prod_idx > 0:
                lines.append(";")
            lines.append(f"INSERT INTO sgt_product (name, description, price, category, brand, tags, image_url, stock, sales, rating, deleted) VALUES")

        name, desc, price, cat, brand, tags, img, stock, sales, rating = generate_product(cat_idx, p, start_id)

        # 转义单引号
        name_esc = name.replace("'", "''")
        desc_esc = desc.replace("'", "''")
        tags_esc = tags.replace("'", "''")

        comma = "," if (prod_idx + 1) % batch_size != 0 and prod_idx < TOTAL_PRODUCTS - 1 else ""
        lines.append(f"('{name_esc}', '{desc_esc}', {price}, '{cat}', '{brand}', '{tags_esc}', '{img}', {stock}, {sales}, {rating}, 0){comma}")

        # 每 83 条记录一个可用于广告的商品 ID
        if prod_idx % 83 == 0:
            products_for_ad.append(start_id + prod_idx)

        prod_idx += 1

lines.append(";")
lines.append("")

# --- 广告位配置 ---
lines.append("-- ============================================================")
lines.append("-- 广告位配置（补充/覆盖，确保 6 个广告位）")
lines.append("-- ============================================================")
lines.append("REPLACE INTO sgt_ad_slot (id, slot_code, slot_name, page_type, position, max_count) VALUES")
lines.append("(1, 'home_banner',    '首页顶部轮播', 'home',    1, 3),")
lines.append("(2, 'home_list_3',    '首页信息流第3位', 'home',    3, 1),")
lines.append("(3, 'search_list_3',  '搜索结果第3位',  'search',  3, 1),")
lines.append("(4, 'search_list_7',  '搜索结果第7位',  'search',  7, 1),")
lines.append("(5, 'detail_bottom',   '商品详情页底部', 'detail',  99, 2),")
lines.append("(6, 'recommend_mix',  '推荐位混合插入', 'recommend', 0, 2);")
lines.append("")

# --- 广告数据 ---
lines.append("-- ============================================================")
lines.append(f"-- 广告数据（{TOTAL_ADS} 条，关联商品和广告位）")
lines.append("-- ============================================================")
lines.append("-- 搜索第3位 (slot_id=3)")
lines.append("INSERT INTO sgt_ad (product_id, slot_id, title, image_url, target_url, bid, status, start_time, end_time, deleted) VALUES")

ad_titles_pool = [
    "限时特惠 不容错过", "爆款直降 抢购中", "新品首发 抢先体验", "满减优惠 折上折",
    "今日特价 限量秒杀", "会员专享 额外折扣", "品牌日 全场大促", "清仓特卖 最后一天",
    "口碑爆款 好评如潮", "智能升级 以旧换新", "夏日清凉 好物推荐", "年度旗舰 首发优惠",
    "品质生活 从这里开始", "开学季 装备升级", "金秋钜惠 满200减30", "双12提前抢",
    "年终盛典 全场满减", "新品尝鲜价 立减100", "热销百万 王者归来", "轻奢好物 值得拥有",
    "黑科技 改变生活", "极致性价比 入手不亏", "颜值担当 出街神器", "抗造耐用好品质",
]

ad_slot_configs = [
    # (slot_id, count)
    (1, 5),   # 首页轮播 5条
    (3, 6),   # 搜索第3位 6条
    (4, 6),   # 搜索第7位 6条
    (5, 4),   # 详情页底部 4条
    (6, 3),   # 推荐位混合 3条
]

ad_idx = 0
for slot_id, count in ad_slot_configs:
    for _ in range(count):
        pid = random.choice(products_for_ad)
        title = random.choice(ad_titles_pool)
        img_seed = ad_idx + 50
        img = f"https://picsum.photos/seed/ad{img_seed}/400/400"
        bid = round(random.uniform(50, 800), 2)
        comma = "," if ad_idx < TOTAL_ADS - 1 else ";"
        lines.append(f"({pid}, {slot_id}, '{title}', '{img}', 'http://localhost:5174/product/{pid}', {bid}, 1, NOW(), DATE_ADD(NOW(), INTERVAL {random.randint(15,60)} DAY), 0){comma}")
        ad_idx += 1

lines.append("")

# --- 用户画像 ---
lines.append("-- ============================================================")
lines.append("-- 用户画像数据（100 个模拟用户）")
lines.append("-- ============================================================")
user_profiles = []
for uid in range(1001, 1101):
    pref_cats = random.sample(CATEGORIES, random.randint(2, 4))
    tag_vector = {
        "price_sensitive": round(random.random(), 1),
        "brand_loyalty": round(random.random(), 1),
        "active_score": round(random.random(), 1),
    }
    for c in CATEGORIES:
        tag_vector[f"category_{c}"] = round(random.random(), 1) if c in pref_cats else round(random.random() * 0.3, 1)

    user_profiles.append((uid, json.dumps(tag_vector, ensure_ascii=False), json.dumps(pref_cats, ensure_ascii=False)))

batch_pf = 0
for i, (uid, tv, pc) in enumerate(user_profiles):
    if i % 10 == 0:
        if i > 0:
            lines.append(";")
        lines.append("INSERT INTO sgt_user_profile (user_id, tag_vector, prefer_categories, last_active_time) VALUES")
    comma = "," if (i+1) % 10 != 0 else ""
    tv_esc = tv.replace("'", "''")
    pc_esc = pc.replace("'", "''")
    lines.append(f"({uid}, '{tv_esc}', '{pc_esc}', DATE_SUB(NOW(), INTERVAL {random.randint(0,7)} DAY)){comma}")
lines.append(";")

sql_content = "\n".join(lines)

with open("docs/big_seed.sql", "w", encoding="utf-8") as f:
    f.write(sql_content)

import sys
sys.stdout.reconfigure(encoding='utf-8')
print(f"Done! Generated:")
print(f"   Products: {TOTAL_PRODUCTS} (categories: {', '.join(CATEGORIES)}, each {PRODUCTS_PER_CATEGORY})")
print(f"   Ads: {ad_idx}")
print(f"   User Profiles: {len(user_profiles)}")
print(f"   Output: docs/big_seed.sql ({len(sql_content)} bytes)")
