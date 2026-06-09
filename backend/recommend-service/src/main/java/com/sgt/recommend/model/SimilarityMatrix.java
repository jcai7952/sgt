package com.sgt.recommend.model;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 相似度矩阵
 * 
 * 存储物品间或用户间的相似度分数
 * Key: id1#id2 (小ID在前，确保唯一性)
 * Value: 相似度分数 [0, 1]
 */
public class SimilarityMatrix {

    private final Map<String, Double> matrix = new ConcurrentHashMap<>();
    private final Map<Long, List<Long>> topKCache = new ConcurrentHashMap<>();

    /**
     * 存入相似度
     */
    public void put(long id1, long id2, double score) {
        String key = buildKey(id1, id2);
        matrix.put(key, score);
    }

    /**
     * 获取相似度
     */
    public double get(long id1, long id2) {
        String key = buildKey(id1, id2);
        return matrix.getOrDefault(key, 0.0);
    }

    /**
     * 获取与目标对象最相似的 topK 个对象
     */
    public List<Long> getTopK(long targetId, int k, Set<Long> excludeIds) {
        List<Map.Entry<Long, Double>> candidates = new ArrayList<>();

        for (Map.Entry<String, Double> entry : matrix.entrySet()) {
            long[] ids = parseKey(entry.getKey());
            long neighbor = -1;
            if (ids[0] == targetId) {
                neighbor = ids[1];
            } else if (ids[1] == targetId) {
                neighbor = ids[0];
            }
            if (neighbor > 0 && !excludeIds.contains(neighbor)) {
                candidates.add(new AbstractMap.SimpleEntry<>(neighbor, entry.getValue()));
            }
        }

        candidates.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<Long> result = new ArrayList<>();
        for (int i = 0; i < Math.min(k, candidates.size()); i++) {
            result.add(candidates.get(i).getKey());
        }
        return result;
    }

    public int size() {
        return matrix.size();
    }

    private String buildKey(long id1, long id2) {
        return id1 < id2 ? id1 + "#" + id2 : id2 + "#" + id1;
    }

    private long[] parseKey(String key) {
        String[] parts = key.split("#");
        return new long[]{Long.parseLong(parts[0]), Long.parseLong(parts[1])};
    }
}
