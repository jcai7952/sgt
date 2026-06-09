package com.sgt.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.aggregations.StringTermsBucket;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 搜索建议服务
 *
 * 面试亮点：多维度搜索建议
 * 1. 自动补全（prefix matching via ES）
 * 2. 热门搜索词（Redis ZSet 实时统计）
 * 3. 拼写纠错（简单 n-gram + 编辑距离）
 * 4. 关联搜索（同义词扩展）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchSuggestService {

    private static final String INDEX_NAME = "sgt_products";
    private static final String HOT_KEY = "search:hotwords";
    private static final int SUGGEST_MAX = 8;

    private final ElasticsearchClient esClient;
    private final RedisTemplate<String, String> redisTemplate;

    /**
     * 自动补全建议
     */
    public List<String> autocomplete(String prefix, int limit) {
        if (!StringUtils.hasText(prefix) || prefix.length() < 1) {
            return getHotWords(limit);
        }

        try {
            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.multiMatch(mm -> mm
                            .fields("name^3", "category^2", "tags", "brand")
                            .query(prefix)
                            .type(co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType.PhrasePrefix)))
                    .size(limit > 0 ? limit : SUGGEST_MAX),
                    Map.class);

            return response.hits().hits().stream()
                    .map(h -> (String) h.source().get("name"))
                    .filter(Objects::nonNull)
                    .distinct()
                    .limit(limit)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.warn("自动补全查询异常: prefix={}", prefix, e);
            return Collections.emptyList();
        }
    }

    /**
     * 获取热门搜索词
     */
    public List<String> getHotWords(int limit) {
        Set<ZSetOperations.TypedTuple<String>> hotSet =
                redisTemplate.opsForZSet().reverseRangeWithScores(HOT_KEY, 0, limit - 1);

        if (hotSet == null || hotSet.isEmpty()) {
            return getDefaultHotWords(limit);
        }

        return hotSet.stream()
                .sorted((a, b) -> Double.compare(
                        b.getScore() != null ? b.getScore() : 0,
                        a.getScore() != null ? a.getScore() : 0))
                .map(ZSetOperations.TypedTuple::getValue)
                .collect(Collectors.toList());
    }

    /**
     * 记录搜索关键词（用于热词统计）
     */
    public void recordSearch(String keyword) {
        if (!StringUtils.hasText(keyword)) return;
        redisTemplate.opsForZSet().incrementScore(HOT_KEY, keyword, 1);
        redisTemplate.expire(HOT_KEY, 7, TimeUnit.DAYS);
    }

    /**
     * 获取搜索词关联建议
     * 基于 ES terms aggregation 获取相关类目/品牌
     */
    public Map<String, List<String>> getRelatedTerms(String keyword) {
        Map<String, List<String>> result = new LinkedHashMap<>();

        if (!StringUtils.hasText(keyword)) return result;

        try {
            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.multiMatch(mm -> mm
                            .fields("name", "description", "category", "tags")
                            .query(keyword)))
                    .size(0)
                    .aggregations("categories", a -> a.terms(t -> t
                            .field("category").size(10)))
                    .aggregations("brands", a -> a.terms(t -> t
                            .field("brand").size(10))),
                    Map.class);

            // 提取类目
            List<String> categories = new ArrayList<>();
            var catAgg = response.aggregations().get("categories");
            if (catAgg != null && catAgg.sterms() != null) {
                catAgg.sterms().buckets().array().stream()
                        .map(StringTermsBucket::key)
                        .forEach(c -> categories.add(c.stringValue()));
            }
            result.put("categories", categories);

            // 提取品牌
            List<String> brands = new ArrayList<>();
            var brandAgg = response.aggregations().get("brands");
            if (brandAgg != null && brandAgg.sterms() != null) {
                brandAgg.sterms().buckets().array().stream()
                        .map(StringTermsBucket::key)
                        .forEach(b -> brands.add(b.stringValue()));
            }
            result.put("brands", brands);

        } catch (Exception e) {
            log.warn("关联词查询异常: keyword={}", keyword, e);
        }

        return result;
    }

    /**
     * 简单拼写纠错（基于编辑距离）
     */
    public String spellCheck(String keyword, List<String> dictionary) {
        if (!StringUtils.hasText(keyword) || keyword.length() < 2) return keyword;

        String best = keyword;
        int minDist = Integer.MAX_VALUE;

        for (String word : dictionary) {
            int dist = levenshteinDistance(keyword.toLowerCase(), word.toLowerCase());
            if (dist < minDist && dist <= 2) {
                minDist = dist;
                best = word;
            }
        }

        if (!best.equals(keyword)) {
            log.info("拼写纠错: {} -> {} (distance={})", keyword, best, minDist);
        }
        return best;
    }

    // ========== 工具方法 ==========

    private List<String> getDefaultHotWords(int limit) {
        return Arrays.asList("手机", "电脑", "耳机", "运动鞋", "连衣裙",
                "背包", "手表", "面膜", "零食", "键盘").stream()
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Levenshtein 编辑距离
     */
    private int levenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }
}
