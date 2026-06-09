package com.sgt.recommend.engine;

import com.sgt.recommend.model.SimilarityMatrix;
import com.sgt.recommend.model.UserItemMatrix;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 基于物品的协同过滤 (ItemCF)
 * 
 * 核心思想：计算物品间的相似度，推荐与用户历史偏好物品相似的其他物品
 * 
 * 优势：
 * - 物品相似度比用户相似度更稳定
 * - 适合物品数 < 用户数的场景
 * - 推荐结果可解释性强："因为看过 X，所以推荐 Y"
 */
@Slf4j
public class ItemCF {

    private final UserItemMatrix matrix;
    private SimilarityMatrix similarityMatrix;

    public ItemCF(UserItemMatrix matrix) {
        this.matrix = matrix;
    }

    /**
     * 构建物品相似度矩阵
     */
    public SimilarityMatrix buildSimilarity() {
        log.info("开始构建 ItemCF 相似度矩阵...");
        SimilarityMatrix simMatrix = new SimilarityMatrix();
        List<Long> items = new ArrayList<>(matrix.getAllItems());

        for (int i = 0; i < items.size(); i++) {
            for (int j = i + 1; j < items.size(); j++) {
                long i1 = items.get(i);
                long i2 = items.get(j);
                double sim = cosineSimilarity(i1, i2);
                if (sim > 0) {
                    simMatrix.put(i1, i2, sim);
                }
            }
        }

        this.similarityMatrix = simMatrix;
        log.info("ItemCF 相似度矩阵构建完成，共 {} 对", simMatrix.size());
        return simMatrix;
    }

    /**
     * 为目标用户推荐 topN 个物品
     * @param targetUserId 目标用户
     * @param topN 推荐数量
     * @param k 每个历史物品取 k 个最相似物品
     */
    public List<Long> recommend(long targetUserId, int topN, int k) {
        if (similarityMatrix == null) {
            buildSimilarity();
        }

        Map<Long, Double> userRatings = matrix.getUserRatings(targetUserId);
        Map<Long, Double> itemScores = new HashMap<>();
        Map<Long, Double> weightSum = new HashMap<>();

        // 对用户交互过的每个物品，取其 k 个相似物品
        for (Map.Entry<Long, Double> entry : userRatings.entrySet()) {
            long itemId = entry.getKey();
            double rating = entry.getValue();

            List<Long> similarItems = similarityMatrix.getTopK(itemId, k, userRatings.keySet());

            for (long simItem : similarItems) {
                double sim = similarityMatrix.get(itemId, simItem);
                itemScores.merge(simItem, sim * rating, Double::sum);
                weightSum.merge(simItem, sim, Double::sum);
            }
        }

        // 归一化排序
        return itemScores.entrySet().stream()
                .map(e -> new AbstractMap.SimpleEntry<>(
                        e.getKey(),
                        weightSum.get(e.getKey()) > 0
                                ? e.getValue() / weightSum.get(e.getKey())
                                : 0.0))
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * 批次获取相似物品（用于商品详情页推荐）
     */
    public List<Long> getSimilarItems(long itemId, int topN) {
        if (similarityMatrix == null) {
            buildSimilarity();
        }
        return similarityMatrix.getTopK(itemId, topN, Collections.singleton(itemId));
    }

    private double cosineSimilarity(long item1, long item2) {
        Map<Long, Double> r1 = matrix.getItemRatings(item1);
        Map<Long, Double> r2 = matrix.getItemRatings(item2);

        Set<Long> commonUsers = new HashSet<>(r1.keySet());
        commonUsers.retainAll(r2.keySet());

        if (commonUsers.isEmpty()) return 0.0;

        double dotProduct = 0.0, norm1 = 0.0, norm2 = 0.0;
        for (long userId : commonUsers) {
            double v1 = r1.get(userId);
            double v2 = r2.get(userId);
            dotProduct += v1 * v2;
            norm1 += v1 * v1;
            norm2 += v2 * v2;
        }

        if (norm1 == 0 || norm2 == 0) return 0.0;
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
