package com.sgt.recommend.engine;

import com.sgt.recommend.model.SimilarityMatrix;
import com.sgt.recommend.model.UserItemMatrix;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 基于用户的协同过滤 (UserCF)
 * 
 * 核心思想：找到与目标用户相似的用户，推荐他们喜欢但目标用户没见过的物品
 * 
 * 步骤:
 * 1. 计算用户间相似度（余弦相似度）
 * 2. 取 topK 个最相似用户
 * 3. 聚合这些用户的评分，推荐 topN 个物品
 * 
 * 面试亮点：
 * - 余弦相似度 vs 皮尔逊相关系数
 * - K值选择过大过小的影响
 * - 冷启动问题和解决方案
 */
@Slf4j
public class UserCF {

    private final UserItemMatrix matrix;
    private SimilarityMatrix similarityMatrix;

    public UserCF(UserItemMatrix matrix) {
        this.matrix = matrix;
    }

    /**
     * 构建用户相似度矩阵
     */
    public SimilarityMatrix buildSimilarity() {
        log.info("开始构建 UserCF 相似度矩阵...");
        SimilarityMatrix simMatrix = new SimilarityMatrix();
        List<Long> users = new ArrayList<>(matrix.getAllUsers());

        for (int i = 0; i < users.size(); i++) {
            for (int j = i + 1; j < users.size(); j++) {
                long u1 = users.get(i);
                long u2 = users.get(j);
                double sim = cosineSimilarity(u1, u2);
                if (sim > 0) {
                    simMatrix.put(u1, u2, sim);
                }
            }
        }

        this.similarityMatrix = simMatrix;
        log.info("UserCF 相似度矩阵构建完成，共 {} 对", simMatrix.size());
        return simMatrix;
    }

    /**
     * 为目标用户推荐 topN 个物品
     * @param targetUserId 目标用户
     * @param topN 推荐数量
     * @param k 最近邻用户数
     */
    public List<Long> recommend(long targetUserId, int topN, int k) {
        if (similarityMatrix == null) {
            buildSimilarity();
        }

        Map<Long, Double> targetRatings = matrix.getUserRatings(targetUserId);
        Set<Long> interactedItems = targetRatings.keySet();

        // 1. 找 topK 相似用户
        List<Long> similarUsers = similarityMatrix.getTopK(targetUserId, k, Collections.emptySet());

        // 2. 聚合相似用户的评分
        Map<Long, Double> itemScores = new HashMap<>();
        Map<Long, Double> weightSum = new HashMap<>();

        for (long neighbor : similarUsers) {
            double sim = similarityMatrix.get(targetUserId, neighbor);
            Map<Long, Double> neighborRatings = matrix.getUserRatings(neighbor);

            for (Map.Entry<Long, Double> entry : neighborRatings.entrySet()) {
                long itemId = entry.getKey();
                if (interactedItems.contains(itemId)) continue;

                itemScores.merge(itemId, sim * entry.getValue(), Double::sum);
                weightSum.merge(itemId, sim, Double::sum);
            }
        }

        // 3. 归一化并排序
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
     * 余弦相似度
     * cos(u1, u2) = (u1 · u2) / (||u1|| * ||u2||)
     */
    private double cosineSimilarity(long user1, long user2) {
        Map<Long, Double> r1 = matrix.getUserRatings(user1);
        Map<Long, Double> r2 = matrix.getUserRatings(user2);

        // 找共同评分的物品
        Set<Long> commonItems = new HashSet<>(r1.keySet());
        commonItems.retainAll(r2.keySet());

        if (commonItems.isEmpty()) return 0.0;

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        // 基于共同评分物品计算
        for (long itemId : commonItems) {
            double v1 = r1.get(itemId);
            double v2 = r2.get(itemId);
            dotProduct += v1 * v2;
            norm1 += v1 * v1;
            norm2 += v2 * v2;
        }

        if (norm1 == 0 || norm2 == 0) return 0.0;
        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
