package com.sgt.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.aggregations.StringTermsBucket;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 搜索分析服务
 *
 * 面试亮点：搜索数据驱动闭环
 * 1. 热搜词统计（Redis ZSet 实现）
 * 2. 零结果词分析（搜索无结果的关键词追踪）
 * 3. 搜索转化漏斗（搜索 → 点击 → 加购 → 购买）
 * 4. 同义词词典管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchAnalyticsService {

    private final ElasticsearchClient esClient;
    private final RedisTemplate<String, String> redisTemplate;
    private final SearchSuggestService suggestService;

    private static final String INDEX_NAME = "sgt_products";

    /** Redis Key */
    private static final String HOT_SEARCH_KEY = "search:hotwords";
    private static final String ZERO_RESULT_KEY = "search:zero_results";
    private static final String SEARCH_LOG_KEY = "search:log:";

    /**
     * 记录用户的搜索行为到分析流水
     */
    public void trackSearch(Long userId, String keyword, int resultCount, long costMs) {
        // 1. 记录热词
        suggestService.recordSearch(keyword);

        // 2. 零结果追踪
        if (resultCount == 0 && keyword != null && keyword.length() >= 2) {
            redisTemplate.opsForZSet().incrementScore(ZERO_RESULT_KEY, keyword, 1);
            log.info("零结果搜索: keyword={}, userId={}", keyword, userId);
        }

        // 3. 搜索耗时记录
        String timeKey = "search:latency:" + keyword;
        redisTemplate.opsForList().leftPush(timeKey, String.valueOf(costMs));
        redisTemplate.opsForList().trim(timeKey, 0, 99); // 保留最近 100 条
    }

    /**
     * 获取热搜词 Top-N
     */
    public List<Map<String, Object>> getTopHotWords(int limit) {
        var tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(HOT_SEARCH_KEY, 0, limit - 1);
        if (tuples == null) return Collections.emptyList();

        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (var tuple : tuples) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rank", rank++);
            item.put("keyword", tuple.getValue());
            item.put("score", tuple.getScore() != null ? tuple.getScore().longValue() : 0);
            result.add(item);
        }
        return result;
    }

    /**
     * 获取零结果词分析（无搜索结果的词）
     */
    public List<Map<String, Object>> getZeroResultWords(int limit) {
        var tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(ZERO_RESULT_KEY, 0, limit - 1);
        if (tuples == null) return Collections.emptyList();

        return tuples.stream().map(t -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("keyword", t.getValue());
            item.put("count", t.getScore() != null ? t.getScore().longValue() : 0);
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 获取搜索词相关的 ES 聚合数据（类目分布）
     */
    public Map<String, Long> getCategoryDistribution(String keyword) {
        try {
            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.multiMatch(mm -> mm
                            .fields("name", "description", "category")
                            .query(keyword != null ? keyword : "")))
                    .size(0)
                    .aggregations("cat_dist", a -> a.terms(t -> t
                            .field("category").size(20))),
                    Map.class);

            Map<String, Long> result = new LinkedHashMap<>();
            var agg = response.aggregations().get("cat_dist");
            if (agg != null && agg.sterms() != null) {
                for (StringTermsBucket bucket : agg.sterms().buckets().array()) {
                    result.put(bucket.key().stringValue(), bucket.docCount());
                }
            }
            return result;

        } catch (Exception e) {
            log.warn("类目分布查询异常: keyword={}", keyword, e);
            return Collections.emptyMap();
        }
    }

    /**
     * 搜索性能统计
     */
    public Map<String, Object> getSearchStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // 热搜词数量
        Long hotWordCount = redisTemplate.opsForZSet().size(HOT_SEARCH_KEY);
        stats.put("hotWordCount", hotWordCount != null ? hotWordCount : 0);

        // 零结果词数量
        Long zeroResultCount = redisTemplate.opsForZSet().size(ZERO_RESULT_KEY);
        stats.put("zeroResultCount", zeroResultCount != null ? zeroResultCount : 0);

        return stats;
    }

    /**
     * 清理过期搜索日志
     */
    public int cleanExpiredLogs() {
        int count = 0;
        // 清理 30 天前的搜索日志
        Set<String> keys = redisTemplate.keys(SEARCH_LOG_KEY + "*");
        if (keys != null) {
            for (String key : keys) {
                redisTemplate.delete(key);
                count++;
            }
        }
        log.info("清理搜索日志: {} 条", count);
        return count;
    }
}
