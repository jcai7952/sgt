package com.sgt.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.*;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Highlight;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.json.JsonData;
import com.sgt.search.vo.SearchRequest;
import com.sgt.search.vo.SearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final String INDEX_NAME = "sgt_products";

    private final ElasticsearchClient esClient;

    /**
     * 全文搜索
     */
    public Map<String, Object> search(SearchRequest request) {
        try {
            // 1. 构建 Bool Query
            List<Query> mustQueries = buildMustQueries(request);
            List<Query> filterQueries = buildFilterQueries(request);

            BoolQuery boolQuery = BoolQuery.of(b -> b
                    .must(mustQueries)
                    .filter(filterQueries));

            // 2. 构建高亮
            Highlight highlight = Highlight.of(h -> h
                    .fields("name", HighlightField.of(hf -> hf
                            .preTags("<em>")
                            .postTags("</em>")
                            .fragmentSize(100)
                            .numberOfFragments(1)))
                    .fields("description", HighlightField.of(hf -> hf
                            .preTags("<em>")
                            .postTags("</em>")
                            .fragmentSize(200)
                            .numberOfFragments(1))));

            // 3. 构建搜索请求，兼容 page 从 0 或 1 开始的调用
            int page = Math.max(0, request.getPage());
            int from = request.getPage() <= 0 ? 0 : (request.getPage() - 1) * request.getPageSize();

            SearchResponse<Map> response = esClient.search(s -> s
                            .index(INDEX_NAME)
                            .query(q -> q.bool(boolQuery))
                            .highlight(highlight)
                            .from(from)
                            .size(request.getPageSize())
                            .sort(st -> { buildSort(request, st); return st; })
                            .trackTotalHits(th -> th.enabled(true)),
                    Map.class);

            // 4. 解析结果
            List<SearchResult> results = parseHits(response);

            // 5. 构建聚合结果
            Map<String, Object> resultMap = new LinkedHashMap<>();
            resultMap.put("total", response.hits().total() != null ? response.hits().total().value() : 0);
            resultMap.put("page", request.getPage());
            resultMap.put("pageSize", request.getPageSize());
            resultMap.put("records", results);

            return resultMap;

        } catch (Exception e) {
            log.error("搜索异常: keyword={}", request.getKeyword(), e);
            Map<String, Object> errorResult = new LinkedHashMap<>();
            errorResult.put("total", 0);
            errorResult.put("page", request.getPage());
            errorResult.put("pageSize", request.getPageSize());
            errorResult.put("records", Collections.emptyList());
            return errorResult;
        }
    }

    /**
     * 搜索建议（自动补全）
     */
    public List<String> suggest(String keyword) {
        if (!StringUtils.hasText(keyword) || keyword.length() < 2) {
            return Collections.emptyList();
        }
        try {
            SearchResponse<Map> response = esClient.search(s -> s
                            .index(INDEX_NAME)
                            .query(q -> q.match(m -> m
                                    .field("name")
                                    .query(keyword)))
                            .size(5),
                    Map.class);

            return response.hits().hits().stream()
                    .map(h -> (String) h.source().get("name"))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("搜索建议异常: keyword={}", keyword, e);
            return Collections.emptyList();
        }
    }

    /**
     * 聚合查询：获取类目/品牌分布
     */
    public Map<String, Object> aggregations(String field) {
        try {
            SearchResponse<Map> response = esClient.search(s -> s
                            .index(INDEX_NAME)
                            .size(0)
                            .aggregations("by_" + field, a -> a
                                    .terms(t -> t.field(field).size(50))),
                    Map.class);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("field", field);
            return result;

        } catch (Exception e) {
            log.error("聚合查询异常: field={}", field, e);
            return Collections.emptyMap();
        }
    }

    // ========== 私有方法 ==========

    /**
     * 构建 must 查询（需要评分）
     */
    private List<Query> buildMustQueries(SearchRequest request) {
        List<Query> musts = new ArrayList<>();
        if (StringUtils.hasText(request.getKeyword())) {
            musts.add(Query.of(q -> q.multiMatch(mm -> mm
                    .fields("name^3", "description^2", "category^1.5", "brand", "tags")
                    .query(request.getKeyword())
                    .type(co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType.BestFields))));
        } else {
            musts.add(Query.of(q -> q.matchAll(ma -> ma)));
        }
        return musts;
    }

    /**
     * 构建 filter 查询（不评分，提升性能）
     */
    private List<Query> buildFilterQueries(SearchRequest request) {
        List<Query> filters = new ArrayList<>();

        if (StringUtils.hasText(request.getCategory())) {
            filters.add(Query.of(q -> q.term(t -> t
                    .field("category")
                    .value(request.getCategory()))));
        }
        if (StringUtils.hasText(request.getBrand())) {
            filters.add(Query.of(q -> q.term(t -> t
                    .field("brand")
                    .value(request.getBrand()))));
        }
        if (request.getPriceMin() != null || request.getPriceMax() != null) {
            filters.add(Query.of(q -> q.range(r -> {
                var rb = r.field("price");
                if (request.getPriceMin() != null) {
                    rb.gte(JsonData.of(request.getPriceMin()));
                }
                if (request.getPriceMax() != null) {
                    rb.lte(JsonData.of(request.getPriceMax()));
                }
                return rb;
            })));
        }
        if (request.getRatingMin() != null) {
            filters.add(Query.of(q -> q.range(r -> r
                    .field("rating")
                    .gte(JsonData.of(request.getRatingMin())))));
        }

        return filters;
    }

    /**
     * 构建排序
     */
    private void buildSort(SearchRequest request,
                           SortOptions.Builder sort) {
        SortOrder order = "asc".equalsIgnoreCase(request.getSortOrder())
                ? SortOrder.Asc : SortOrder.Desc;

        switch (request.getSortBy()) {
            case "price":
                sort.field(f -> f.field("price").order(order));
                break;
            case "sales":
                sort.field(f -> f.field("sales").order(order));
                break;
            case "rating":
                sort.field(f -> f.field("rating").order(order));
                break;
            default:
                sort.score(s -> s.order(order));
                break;
        }
    }

    /**
     * 解析搜索结果
     */
    @SuppressWarnings("unchecked")
    private List<SearchResult> parseHits(SearchResponse<Map> response) {
        List<SearchResult> results = new ArrayList<>();
        for (Hit<Map> hit : response.hits().hits()) {
            Map<String, Object> source = hit.source();
            if (source == null) continue;

            SearchResult result = SearchResult.builder()
                    .id(hit.id())
                    .score(hit.score() != null ? hit.score() : 0.0)
                    .name(getHighlightField(hit, "name", source, "name"))
                    .description(getHighlightField(hit, "description", source, "description"))
                    .category(getStr(source, "category"))
                    .brand(getStr(source, "brand"))
                    .price(toBigDecimal(source.get("price")))
                    .sales(toInt(source.get("sales")))
                    .rating(toDouble(source.get("rating")))
                    .imageUrl(getStr(source, "imageUrl"))
                    .tags(getStr(source, "tags"))
                    .build();

            results.add(result);
        }
        return results;
    }

    private String getHighlightField(Hit<Map> hit, String field, Map<String, Object> source, String fallback) {
        if (hit.highlight() != null && hit.highlight().containsKey(field)) {
            List<String> fragments = hit.highlight().get(field);
            if (fragments != null && !fragments.isEmpty()) {
                return fragments.get(0);
            }
        }
        return getStr(source, fallback);
    }

    private String getStr(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : "";
    }

    private BigDecimal toBigDecimal(Object obj) {
        if (obj == null) return BigDecimal.ZERO;
        return new BigDecimal(obj.toString());
    }

    private Integer toInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) return ((Number) obj).intValue();
        return Integer.parseInt(obj.toString());
    }

    private Double toDouble(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        return Double.parseDouble(obj.toString());
    }
}
