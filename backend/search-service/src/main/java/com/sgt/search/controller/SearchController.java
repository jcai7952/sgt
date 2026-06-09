package com.sgt.search.controller;

import com.sgt.common.entity.Product;
import com.sgt.common.mapper.ProductMapper;
import com.sgt.common.vo.Result;
import com.sgt.search.service.*;
import com.sgt.search.vo.SearchRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final ProductIndexService productIndexService;
    private final SearchAnalyticsService analyticsService;
    private final SearchSuggestService suggestService;
    private final SearchFilterService filterService;
    private final ProductMapper productMapper;

    /**
     * 商品搜索
     * POST /api/search
     */
    @PostMapping
    public Result<Map<String, Object>> search(@RequestBody SearchRequest request) {
        Map<String, Object> result = searchService.search(request);
        return Result.ok(result);
    }

    /**
     * 搜索建议（自动补全）
     * GET /api/search/suggest?keyword=xxx
     */
    @GetMapping("/suggest")
    public Result<List<String>> suggest(@RequestParam String keyword) {
        List<String> suggestions = searchService.suggest(keyword);
        return Result.ok(suggestions);
    }

    /**
     * 热门搜索词
     * GET /api/search/hotwords?limit=10
     */
    @GetMapping("/hotwords")
    public Result<List<Map<String, Object>>> hotwords(
            @RequestParam(defaultValue = "10") int limit) {
        return Result.ok(analyticsService.getTopHotWords(limit));
    }

    /**
     * 拼写纠错
     * GET /api/search/spellcheck?keyword=xxx
     */
    @GetMapping("/spellcheck")
    public Result<Map<String, Object>> spellcheck(@RequestParam String keyword) {
        // 用现有的热词做词典
        List<Map<String, Object>> hotWords = analyticsService.getTopHotWords(50);
        List<String> dictionary = hotWords.stream()
                .map(m -> m.get("keyword").toString())
                .toList();

        String corrected = suggestService.spellCheck(keyword, dictionary);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("original", keyword);
        result.put("corrected", corrected);
        return Result.ok(result);
    }

    /**
     * 关联搜索词（类目+品牌分布）
     * GET /api/search/related?keyword=xxx
     */
    @GetMapping("/related")
    public Result<Map<String, List<String>>> related(@RequestParam String keyword) {
        return Result.ok(suggestService.getRelatedTerms(keyword));
    }

    /**
     * 搜索分析 - 热搜榜
     * GET /api/search/analytics/hotwords?limit=20
     */
    @GetMapping("/analytics/hotwords")
    public Result<List<Map<String, Object>>> analyticsHotwords(
            @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(analyticsService.getTopHotWords(limit));
    }

    /**
     * 搜索分析 - 零结果词
     * GET /api/search/analytics/zero-results?limit=20
     */
    @GetMapping("/analytics/zero-results")
    public Result<List<Map<String, Object>>> zeroResults(
            @RequestParam(defaultValue = "20") int limit) {
        return Result.ok(analyticsService.getZeroResultWords(limit));
    }

    /**
     * 搜索分析 - 统计摘要
     * GET /api/search/analytics/stats
     */
    @GetMapping("/analytics/stats")
    public Result<Map<String, Object>> searchStats() {
        return Result.ok(analyticsService.getSearchStats());
    }

    /**
     * 搜索分析 - 类目分布
     * GET /api/search/analytics/category-dist?keyword=xxx
     */
    @GetMapping("/analytics/category-dist")
    public Result<Map<String, Long>> categoryDist(
            @RequestParam(defaultValue = "") String keyword) {
        return Result.ok(analyticsService.getCategoryDistribution(keyword));
    }

    /**
     * 全量重建索引
     * POST /api/search/reindex
     */
    @PostMapping("/reindex")
    public Result<String> reindex() {
        productIndexService.fullSync();
        return Result.ok("全量索引重建已触发");
    }
}

/**
 * 商品详情接口（与搜索服务部署在一起）
 */
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
class ProductController {

    private final ProductMapper productMapper;

    /**
     * 获取商品详情
     * GET /api/products/{id}
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> getProduct(@PathVariable Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            return Result.error("商品不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("description", product.getDescription());
        data.put("price", product.getPrice());
        data.put("category", product.getCategory());
        data.put("brand", product.getBrand());
        data.put("tags", product.getTags());
        data.put("imageUrl", product.getImageUrl());
        data.put("stock", product.getStock());
        data.put("sales", product.getSales());
        data.put("rating", product.getRating());
        return Result.ok(data);
    }
}
