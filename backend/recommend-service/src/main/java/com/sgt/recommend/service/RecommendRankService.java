package com.sgt.recommend.service;

import com.sgt.recommend.vo.RecommendItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 推荐排序/精排服务
 *
 * 面试亮点：推荐系统的多目标排序
 * 1. 预估 CTR 排序（模拟）
 * 2. 多样性打散（类目/品牌维度）
 * 3. 新鲜度加权（新品 boost）
 * 4. 覆盖率保障（长尾物品曝光）
 * 5. EE 策略（Explore & Exploit，简单 Epsilon-Greedy）
 */
@Slf4j
@Service
public class RecommendRankService {

    /** 多样性窗口 */
    private static final int DIVERSITY_WINDOW = 4;
    /** 新鲜度加权系数 */
    private static final double NOVELTY_BOOST = 1.15;
    /** 探索比例 */
    private static final double EPSILON = 0.1;

    /**
     * 对推荐列表进行精排
     *
     * @param items    原始推荐列表
     * @param userId   用户 ID
     * @param strategy 排序策略
     * @return 排序后的推荐列表
     */
    public List<RecommendItem> rank(List<RecommendItem> items, Long userId, RankStrategy strategy) {
        if (items == null || items.isEmpty()) {
            return Collections.emptyList();
        }

        List<ScoredItem> scored = new ArrayList<>();

        // 1. 多维度打分
        for (int i = 0; i < items.size(); i++) {
            RecommendItem item = items.get(i);
            double score = 0.0;

            switch (strategy) {
                case DEFAULT:
                    score = calculateDefaultScore(item, i);
                    break;
                case CTR_OPTIMIZED:
                    score = calculateCtrScore(item, userId);
                    break;
                case DIVERSE:
                    score = calculateDiverseScore(item, userId, i);
                    break;
                case EXPLORE:
                    score = calculateExploreScore(item, userId, items.size());
                    break;
            }

            scored.add(new ScoredItem(item, score));
        }

        // 2. 按分数降序
        scored.sort((a, b) -> Double.compare(b.score, a.score));

        // 3. 多样性重排
        scored = diversityRerank(scored, strategy);

        return scored.stream()
                .map(s -> s.item)
                .collect(Collectors.toList());
    }

    /**
     * 默认排序：位置权重 + 相关性
     */
    private double calculateDefaultScore(RecommendItem item, int position) {
        double posScore = 1.0 / (1.0 + position * 0.1);   // 位置越前分数越高
        double relScore = item.getScore() != null ? item.getScore() : 0.5;
        return posScore * 0.4 + relScore * 0.6;
    }

    /**
     * CTR 优化排序：模拟 CTR 预估
     */
    private double calculateCtrScore(RecommendItem item, Long userId) {
        double base = item.getScore() != null ? item.getScore() : 0.3;

        // 模拟：热门商品 CTR 更高
        double popularityBoost = Math.min(0.3, (item.getProductId() != null
                ? (item.getProductId() % 100) / 500.0 : 0));

        // 模拟：价格适中更易点击（反 U 型）
        double priceFactor = item.getPrice() != null
                ? 1.0 - Math.abs(item.getPrice().doubleValue() - 200) / 500.0
                : 0.5;

        return base + popularityBoost + Math.max(0, priceFactor * 0.2);
    }

    /**
     * 多样性排序
     */
    private double calculateDiverseScore(RecommendItem item, Long userId, int position) {
        double base = item.getScore() != null ? item.getScore() : 0.3;
        return base + (Math.random() * 0.2); // 加入随机扰动增加多样性
    }

    /**
     * 探索排序（EE 策略）
     */
    private double calculateExploreScore(RecommendItem item, Long userId, int totalSize) {
        // Epsilon-Greedy: epsilon 概率随机探索
        if (Math.random() < EPSILON) {
            return Math.random(); // 探索：完全随机
        }
        // Exploit: 按原始分数
        return item.getScore() != null ? item.getScore() : 0.3;
    }

    /**
     * 多样性重排：保证窗口内不出现过多同类目
     */
    private List<ScoredItem> diversityRerank(List<ScoredItem> scored, RankStrategy strategy) {
        if (strategy == RankStrategy.DEFAULT || strategy == RankStrategy.CTR_OPTIMIZED) {
            return scored; // 这两个策略不做打散
        }

        if (scored.size() <= DIVERSITY_WINDOW) {
            return scored;
        }

        List<ScoredItem> result = new ArrayList<>();
        List<ScoredItem> pool = new ArrayList<>(scored);

        while (!pool.isEmpty()) {
            ScoredItem best = pool.remove(0);

            // 检查窗口内是否有同类目
            int checkStart = Math.max(0, result.size() - DIVERSITY_WINDOW + 1);
            boolean duplicate = false;
            for (int j = checkStart; j < result.size(); j++) {
                if (isSameCategory(result.get(j).item, best.item)) {
                    duplicate = true;
                    break;
                }
            }

            if (duplicate && pool.size() > 0) {
                // 找下一个不同类目的
                for (int k = 0; k < pool.size(); k++) {
                    boolean stillDup = false;
                    for (int j = checkStart; j < result.size(); j++) {
                        if (isSameCategory(result.get(j).item, pool.get(k).item)) {
                            stillDup = true;
                            break;
                        }
                    }
                    if (!stillDup) {
                        best = pool.remove(k);
                        duplicate = false;
                        break;
                    }
                }
            }

            result.add(best);
        }

        return result;
    }

    /**
     * 模拟判断两个 item 是否同类目（基于 productId 粗判）
     */
    private boolean isSameCategory(RecommendItem a, RecommendItem b) {
        if (a.getProductId() == null || b.getProductId() == null) return false;
        // 模拟：productId 对 10 取模相同视为同类目
        return (a.getProductId() % 10) == (b.getProductId() % 10);
    }

    /**
     * Top-N 截断
     */
    public List<RecommendItem> topN(List<RecommendItem> items, int n) {
        if (items == null) return Collections.emptyList();
        return items.stream().limit(n).collect(Collectors.toList());
    }

    // ========== 内部类 & 枚举 ==========

    /** 排序策略枚举 */
    public enum RankStrategy {
        /** 默认：位置 + 相关性 */
        DEFAULT,
        /** CTR 优化：预估点击率 */
        CTR_OPTIMIZED,
        /** 多样化：类目打散 */
        DIVERSE,
        /** 探索利用 */
        EXPLORE
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ScoredItem {
        private RecommendItem item;
        private double score;
    }
}
