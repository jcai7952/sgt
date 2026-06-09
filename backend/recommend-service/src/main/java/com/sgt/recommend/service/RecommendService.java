package com.sgt.recommend.service;

import com.sgt.common.entity.UserBehavior;
import com.sgt.common.entity.UserProfile;
import com.sgt.common.mapper.ProductMapper;
import com.sgt.common.mapper.UserBehaviorMapper;
import com.sgt.common.mapper.UserProfileMapper;
import com.sgt.recommend.engine.ItemCF;
import com.sgt.recommend.engine.UserCF;
import com.sgt.recommend.model.UserItemMatrix;
import com.sgt.recommend.vo.RecommendItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 推荐服务 - 统一入口
 * 
 * 策略:
 * - 登录用户 > UserCF/ItemCF 混合推荐
 * - 未登录   > 热门排序 + 随机多样性
 * - 详情页   > ItemCF 相似物品推荐
 */
@Slf4j
@Service
public class RecommendService {

    private final UserBehaviorMapper behaviorMapper;
    private final UserProfileMapper profileMapper;
    private final ProductMapper productMapper;

    private UserItemMatrix userItemMatrix;
    private UserCF userCF;
    private ItemCF itemCF;

    public RecommendService(UserBehaviorMapper behaviorMapper,
                            UserProfileMapper profileMapper,
                            ProductMapper productMapper) {
        this.behaviorMapper = behaviorMapper;
        this.profileMapper = profileMapper;
        this.productMapper = productMapper;
    }

    @PostConstruct
    public void init() {
        buildMatrix();
        log.info("推荐引擎初始化完成: {} 用户, {} 物品",
                userItemMatrix.userCount(), userItemMatrix.itemCount());
    }

    /**
     * 首页个性化推荐
     */
    public List<RecommendItem> recommendForHome(Long userId, int topN) {
        if (userId != null && hasHistory(userId)) {
            // 有行为记录，UserCF 推荐
            List<Long> itemIds = userCF.recommend(userId, topN, 20);
            return fillItems(itemIds, "UserCF");
        }
        // 冷启动：热门推荐
        return getHotRecommend(topN);
    }

    /**
     * 商品详情页 - 相似推荐
     */
    public List<RecommendItem> recommendSimilar(Long productId, int topN) {
        List<Long> itemIds = itemCF.getSimilarItems(productId, topN);
        return fillItems(itemIds, "ItemCF");
    }

    /**
     * 混合推荐（UserCF + ItemCF 加权融合）
     */
    public List<RecommendItem> recommendHybrid(Long userId, int topN) {
        List<Long> userCfItems = userCF.recommend(userId, topN * 2, 30);
        List<Long> itemCfItems = itemCF.recommend(userId, topN * 2, 10);

        // 加权融合 (UserCF: 0.6, ItemCF: 0.4)
        Map<Long, Double> scores = new LinkedHashMap<>();
        for (int i = 0; i < userCfItems.size(); i++) {
            scores.merge(userCfItems.get(i), 0.6 * (1.0 - (double) i / userCfItems.size()), Double::sum);
        }
        for (int i = 0; i < itemCfItems.size(); i++) {
            scores.merge(itemCfItems.get(i), 0.4 * (1.0 - (double) i / itemCfItems.size()), Double::sum);
        }

        List<Long> finalItems = scores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        return fillItems(finalItems, "Hybrid");
    }

    /**
     * 重建推荐矩阵（管理后台触发）
     */
    public String rebuild() {
        buildMatrix();
        return "矩阵重建完成: " + userItemMatrix.userCount() + " 用户, " + userItemMatrix.itemCount() + " 物品";
    }

    // ========== 私有方法 ==========

    private void buildMatrix() {
        this.userItemMatrix = new UserItemMatrix();
        List<UserBehavior> behaviors = behaviorMapper.selectList(null);

        // 行为类型 -> 评分映射
        for (UserBehavior b : behaviors) {
            double rating = behaviorToRating(b.getBehaviorType());
            userItemMatrix.addRating(b.getUserId(), b.getItemId(), rating);
        }

        this.userCF = new UserCF(userItemMatrix);
        this.itemCF = new ItemCF(userItemMatrix);
        userCF.buildSimilarity();
        itemCF.buildSimilarity();
    }

    private double behaviorToRating(Integer type) {
        if (type == null) return 1.0;
        switch (type) {
            case 1: return 1.0;  // 曝光
            case 2: return 2.5;  // 点击
            case 3: return 4.0;  // 收藏
            case 4: return 4.5;  // 加购
            case 5: return 5.0;  // 购买
            default: return 1.0;
        }
    }

    private boolean hasHistory(Long userId) {
        Map<Long, Double> ratings = userItemMatrix.getUserRatings(userId);
        return ratings != null && !ratings.isEmpty();
    }

    private List<RecommendItem> getHotRecommend(int topN) {
        // 从 ES 或 MySQL 查询热门商品
        List<com.sgt.common.entity.Product> hotProducts = productMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.sgt.common.entity.Product>()
                        .orderByDesc(com.sgt.common.entity.Product::getSales)
                        .last("LIMIT " + topN));

        return hotProducts.stream()
                .map(p -> RecommendItem.builder()
                        .productId(p.getId())
                        .productName(p.getName())
                        .price(p.getPrice())
                        .imageUrl(p.getImageUrl())
                        .score(0.0)
                        .reason("热门推荐")
                        .build())
                .collect(Collectors.toList());
    }

    private List<RecommendItem> fillItems(List<Long> itemIds, String reason) {
        if (itemIds.isEmpty()) return Collections.emptyList();
        List<com.sgt.common.entity.Product> products = productMapper.selectBatchIds(itemIds);

        Map<Long, com.sgt.common.entity.Product> productMap = products.stream()
                .collect(Collectors.toMap(com.sgt.common.entity.Product::getId, p -> p));

        return itemIds.stream()
                .filter(productMap::containsKey)
                .map(id -> {
                    com.sgt.common.entity.Product p = productMap.get(id);
                    return RecommendItem.builder()
                            .productId(p.getId())
                            .productName(p.getName())
                            .price(p.getPrice())
                            .imageUrl(p.getImageUrl())
                            .score(0.0)
                            .reason(reason)
                            .build();
                })
                .collect(Collectors.toList());
    }
}
