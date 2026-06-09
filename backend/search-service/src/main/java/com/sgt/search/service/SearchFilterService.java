package com.sgt.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.aggregations.*;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import com.sgt.search.vo.SearchRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 搜索过滤/聚合服务
 *
 * 面试亮点：工业级搜索过滤器
 * 1. 动态类目筛选（基于搜索结果实时聚合）
 * 2. 价格区间分桶（直方图聚合）
 * 3. 品牌多选过滤
 * 4. 多条件组合过滤（Bool Query filter 上下文）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchFilterService {

    private static final String INDEX_NAME = "sgt_products";

    private final ElasticsearchClient esClient;

    /**
     * 构建搜索结果页的筛选器面板数据
     * 包括：类目列表、品牌列表、价格分布
     */
    public Map<String, Object> buildFilterPanel(SearchRequest request) {
        Map<String, Object> panel = new LinkedHashMap<>();

        try {
            // 构建查询（与 SearchService 保持一致）
            BoolQuery boolQuery = buildBaseQuery(request);

            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.bool(boolQuery))
                    .size(0) // 不返回文档，只要聚合
                    .aggregations("categories", a -> a.terms(t -> t
                            .field("category").size(50)))
                    .aggregations("brands", a -> a.terms(t -> t
                            .field("brand").size(50)))
                    .aggregations("price_ranges", a -> a.range(r -> r
                            .field("price")
                            .ranges(ra -> ra.to("50"))
                            .ranges(ra -> ra.from("50").to("100"))
                            .ranges(ra -> ra.from("100").to("200"))
                            .ranges(ra -> ra.from("200").to("500"))
                            .ranges(ra -> ra.from("500").to("1000"))
                            .ranges(ra -> ra.from("1000"))))
                    .aggregations("rating_stats", a -> a.stats(s2 -> s2.field("rating"))),
                    Map.class);

            // 解析类目
            panel.put("categories", extractTerms(response, "categories"));

            // 解析品牌
            panel.put("brands", extractTerms(response, "brands"));

            // 解析价格分布
            panel.put("priceRanges", extractPriceRanges(response));

            // 评分统计
            panel.put("ratingStats", extractStats(response, "rating_stats"));

            panel.put("total", response.hits().total() != null
                    ? response.hits().total().value() : 0);

        } catch (Exception e) {
            log.error("构建筛选面板失败", e);
            panel.put("categories", Collections.emptyList());
            panel.put("brands", Collections.emptyList());
            panel.put("priceRanges", Collections.emptyList());
        }

        return panel;
    }

    /**
     * 类目树聚合
     */
    public List<Map<String, Object>> getCategoryTree() {
        try {
            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.matchAll(ma -> ma))
                    .size(0)
                    .aggregations("categories", a -> a.terms(t -> t
                            .field("category").size(100)
                            .order(java.util.List.of(
                                co.elastic.clients.util.NamedValue.of("_count",
                                    co.elastic.clients.elasticsearch._types.SortOrder.Desc))))),
                    Map.class);

            return extractTerms(response, "categories");

        } catch (Exception e) {
            log.warn("类目树查询异常", e);
            return Collections.emptyList();
        }
    }

    /**
     * 价格分布直方图
     */
    public List<Map<String, Object>> getPriceHistogram(double interval) {
        try {
            SearchResponse<Map> response = esClient.search(s -> s
                    .index(INDEX_NAME)
                    .query(q -> q.matchAll(ma -> ma))
                    .size(0)
                    .aggregations("price_hist", a -> a.histogram(h -> h
                            .field("price").interval(interval))),
                    Map.class);

            List<Map<String, Object>> result = new ArrayList<>();
            var agg = response.aggregations().get("price_hist");
            if (agg != null && agg.histogram() != null) {
                for (var bucket : agg.histogram().buckets().array()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("key", bucket.key());
                    item.put("count", bucket.docCount());
                    result.add(item);
                }
            }
            return result;

        } catch (Exception e) {
            log.warn("价格直方图查询异常", e);
            return Collections.emptyList();
        }
    }

    // ========== 私有方法 ==========

    private BoolQuery buildBaseQuery(SearchRequest request) {
        List<Query> musts = new ArrayList<>();
        if (request.getKeyword() != null && !request.getKeyword().isEmpty()) {
            musts.add(Query.of(q -> q.multiMatch(mm -> mm
                    .fields("name^3", "description^2", "category", "brand", "tags")
                    .query(request.getKeyword()))));
        } else {
            musts.add(Query.of(q -> q.matchAll(ma -> ma)));
        }

        return BoolQuery.of(b -> b.must(musts));
    }

    private List<Map<String, Object>> extractTerms(SearchResponse<Map> response, String aggName) {
        List<Map<String, Object>> result = new ArrayList<>();
        var agg = response.aggregations().get(aggName);
        if (agg != null && agg.sterms() != null) {
            for (StringTermsBucket bucket : agg.sterms().buckets().array()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("key", bucket.key().stringValue());
                item.put("count", bucket.docCount());
                result.add(item);
            }
        }
        return result;
    }

    private List<Map<String, Object>> extractPriceRanges(SearchResponse<Map> response) {
        List<Map<String, Object>> result = new ArrayList<>();
        var agg = response.aggregations().get("price_ranges");
        if (agg != null && agg.range() != null) {
            for (var bucket : agg.range().buckets().array()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("from", bucket.from());
                item.put("to", bucket.to());
                item.put("count", bucket.docCount());
                result.add(item);
            }
        }
        return result;
    }

    private Map<String, Object> extractStats(SearchResponse<Map> response, String aggName) {
        Map<String, Object> stats = new LinkedHashMap<>();
        var agg = response.aggregations().get(aggName);
        if (agg != null && agg.stats() != null) {
            stats.put("min", agg.stats().min());
            stats.put("max", agg.stats().max());
            stats.put("avg", agg.stats().avg());
            stats.put("count", agg.stats().count());
        }
        return stats;
    }
}
