package com.sgt.recommend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 相似度计算服务
 *
 * 面试亮点：工程化的相似度计算引擎
 * 1. 余弦相似度（标准协同过滤）
 * 2. 皮尔逊相关系数（消除用户评分偏差）
 * 3. Jaccard 相似度（适用于隐式反馈/集合操作）
 * 4. 带时间衰减的相似度（越近的行为权重越高）
 */
@Slf4j
@Service
public class SimilarityCalcService {

    /**
     * 余弦相似度
     *
     * cos(A, B) = (A·B) / (||A|| * ||B||)
     */
    public double cosineSimilarity(Map<Long, Double> vectorA, Map<Long, Double> vectorB) {
        if (vectorA == null || vectorB == null || vectorA.isEmpty() || vectorB.isEmpty()) {
            return 0.0;
        }

        Set<Long> commonKeys = new HashSet<>(vectorA.keySet());
        commonKeys.retainAll(vectorB.keySet());

        if (commonKeys.isEmpty()) return 0.0;

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        // 先算公共部分
        for (Long key : commonKeys) {
            double a = vectorA.get(key);
            double b = vectorB.get(key);
            dotProduct += a * b;
        }

        // 计算范数（全量）
        for (double v : vectorA.values()) normA += v * v;
        for (double v : vectorB.values()) normB += v * v;

        if (normA == 0.0 || normB == 0.0) return 0.0;

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * 皮尔逊相关系数
     *
     * pearson = cov(A,B) / (std(A) * std(B))
     */
    public double pearsonCorrelation(Map<Long, Double> vectorA, Map<Long, Double> vectorB) {
        if (vectorA == null || vectorB == null) return 0.0;

        Set<Long> commonKeys = new HashSet<>(vectorA.keySet());
        commonKeys.retainAll(vectorB.keySet());

        if (commonKeys.size() < 2) return 0.0;

        int n = commonKeys.size();

        // 计算均值
        double meanA = 0.0, meanB = 0.0;
        for (Long key : commonKeys) {
            meanA += vectorA.get(key);
            meanB += vectorB.get(key);
        }
        meanA /= n;
        meanB /= n;

        // 计算协方差和标准差
        double cov = 0.0, stdA = 0.0, stdB = 0.0;
        for (Long key : commonKeys) {
            double da = vectorA.get(key) - meanA;
            double db = vectorB.get(key) - meanB;
            cov += da * db;
            stdA += da * da;
            stdB += db * db;
        }

        if (stdA == 0.0 || stdB == 0.0) return 0.0;

        return cov / (Math.sqrt(stdA) * Math.sqrt(stdB));
    }

    /**
     * Jaccard 相似度（适用于集合操作）
     *
     * J(A, B) = |A ∩ B| / |A ∪ B|
     */
    public double jaccardSimilarity(Set<Long> setA, Set<Long> setB) {
        if (setA == null || setB == null || setA.isEmpty() || setB.isEmpty()) {
            return 0.0;
        }

        Set<Long> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);

        Set<Long> union = new HashSet<>(setA);
        union.addAll(setB);

        if (union.isEmpty()) return 0.0;

        return (double) intersection.size() / union.size();
    }

    /**
     * 带时间衰减的加权相似度
     *
     * 越近的行为权重越高: weight = e^(-λ * days)
     */
    public Map<Long, Double> applyTimeDecay(Map<Long, Double> ratings,
                                             Map<Long, Long> timestampsMs,
                                             double decayRate) {
        if (ratings == null || timestampsMs == null) return ratings;

        long now = System.currentTimeMillis();
        Map<Long, Double> decayed = new LinkedHashMap<>();

        for (Map.Entry<Long, Double> entry : ratings.entrySet()) {
            Long timestamp = timestampsMs.get(entry.getKey());
            if (timestamp == null) {
                decayed.put(entry.getKey(), entry.getValue());
                continue;
            }

            long daysDiff = (now - timestamp) / (24 * 3600 * 1000);
            double weight = Math.exp(-decayRate * daysDiff);
            decayed.put(entry.getKey(), entry.getValue() * weight);
        }

        return decayed;
    }

    /**
     * 获取 Top-K 最相似的结果
     */
    public List<Map.Entry<Long, Double>> topKSimilar(
            long targetId,
            Map<Long, Map<Long, Double>> allVectors,
            int k,
            Set<Long> excludeIds) {
        if (allVectors == null || !allVectors.containsKey(targetId)) {
            return Collections.emptyList();
        }

        Map<Long, Double> targetVector = allVectors.get(targetId);
        List<Map.Entry<Long, Double>> similarities = new ArrayList<>();

        for (Map.Entry<Long, Map<Long, Double>> entry : allVectors.entrySet()) {
            if (entry.getKey() == targetId || (excludeIds != null && excludeIds.contains(entry.getKey()))) {
                continue;
            }

            double sim = cosineSimilarity(targetVector, entry.getValue());
            if (sim > 0) {
                similarities.add(new AbstractMap.SimpleEntry<>(entry.getKey(), sim));
            }
        }

        similarities.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        return similarities.stream()
                .limit(k)
                .collect(Collectors.toList());
    }

    /**
     * 归一化向量（Min-Max）
     */
    public Map<Long, Double> normalize(Map<Long, Double> vector) {
        if (vector == null || vector.isEmpty()) return vector;

        double min = Double.MAX_VALUE;
        double max = Double.MIN_VALUE;
        for (double v : vector.values()) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }

        if (max == min) return vector;

        Map<Long, Double> normalized = new LinkedHashMap<>();
        for (Map.Entry<Long, Double> entry : vector.entrySet()) {
            normalized.put(entry.getKey(), (entry.getValue() - min) / (max - min));
        }
        return normalized;
    }

    /**
     * 欧几里得距离转相似度
     *
     * sim = 1 / (1 + dist)
     */
    public double euclideanSimilarity(Map<Long, Double> vectorA, Map<Long, Double> vectorB) {
        if (vectorA == null || vectorB == null) return 0.0;

        Set<Long> allKeys = new HashSet<>(vectorA.keySet());
        allKeys.addAll(vectorB.keySet());

        double sumSq = 0.0;
        for (Long key : allKeys) {
            double a = vectorA.getOrDefault(key, 0.0);
            double b = vectorB.getOrDefault(key, 0.0);
            sumSq += (a - b) * (a - b);
        }

        return 1.0 / (1.0 + Math.sqrt(sumSq));
    }
}
