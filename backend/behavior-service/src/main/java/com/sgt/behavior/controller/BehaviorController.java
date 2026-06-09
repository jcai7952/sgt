package com.sgt.behavior.controller;

import com.sgt.behavior.service.BehaviorAnalyzeService;
import com.sgt.behavior.service.ClickStreamService;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.UserBehaviorMapper;
import com.sgt.common.vo.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 用户行为收集 + 分析 API
 *
 * 面试亮点：
 * - 前端 navigator.sendBeacon 异步上报，不阻塞主流程
 * - 后端轻量存储 + 离线任务定期聚合
 * - 支持批量上报减少请求数
 * - 转化漏斗、RFM分层、点击流分析等数据洞察
 */
@Slf4j
@RestController
@RequestMapping("/behavior")
@RequiredArgsConstructor
public class BehaviorController {

    private final UserBehaviorMapper behaviorMapper;
    private final BehaviorAnalyzeService analyzeService;
    private final ClickStreamService clickStreamService;

    // ========== 行为上报 ==========

    /**
     * 单条行为上报
     * POST /api/behavior/track
     * 兼容 behaviorType: "click" 字符串 或 1/2/3/4/5 整数
     */
    @PostMapping("/track")
    public Result<String> track(@RequestBody Map<String, Object> body) {
        UserBehavior behavior = buildBehavior(body);
        behavior.setTimestamp(LocalDateTime.now());
        behaviorMapper.insert(behavior);
        return Result.ok("ok");
    }

    /**
     * 批量行为上报
     * POST /api/behavior/batch
     */
    @PostMapping("/batch")
    public Result<String> trackBatch(@RequestBody List<Map<String, Object>> bodies) {
        for (Map<String, Object> body : bodies) {
            UserBehavior b = buildBehavior(body);
            b.setTimestamp(LocalDateTime.now());
            behaviorMapper.insert(b);
        }
        return Result.ok("ok, batch size: " + bodies.size());
    }

    // ========== 行为分析 ==========

    /**
     * 转化漏斗
     * GET /api/behavior/analytics/funnel?startDate=2026-06-01&endDate=2026-06-09
     */
    @GetMapping("/analytics/funnel")
    public Result<List<Map<String, Object>>> funnel(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LocalDateTime start = parseDateTime(startDate, true);
        LocalDateTime end = parseDateTime(endDate, false);
        return Result.ok(analyzeService.getConversionFunnel(start, end));
    }

    /**
     * 日活跃用户数
     * GET /api/behavior/analytics/dau?date=2026-06-09
     */
    @GetMapping("/analytics/dau")
    public Result<Map<String, Object>> dau(
            @RequestParam(required = false) String date) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("date", d.toString());
        result.put("dau", analyzeService.getDailyActiveUsers(d));
        return Result.ok(result);
    }

    /**
     * 用户活跃度热力图（按小时）
     * GET /api/behavior/analytics/heatmap?date=2026-06-09
     */
    @GetMapping("/analytics/heatmap")
    public Result<List<Map<String, Object>>> heatmap(
            @RequestParam(required = false) String date) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return Result.ok(analyzeService.getActivityHeatmap(d));
    }

    /**
     * 商品热度排行
     * GET /api/behavior/analytics/hot-items?date=2026-06-09&limit=20
     */
    @GetMapping("/analytics/hot-items")
    public Result<List<Map<String, Object>>> hotItems(
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "20") int limit) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return Result.ok(analyzeService.getHotItems(d, limit));
    }

    /**
     * RFM 用户分层
     * GET /api/behavior/analytics/segments?topN=20
     */
    @GetMapping("/analytics/segments")
    public Result<List<Map<String, Object>>> segments(
            @RequestParam(defaultValue = "20") int topN) {
        return Result.ok(analyzeService.getUserSegments(topN));
    }

    /**
     * 行为趋势对比
     * GET /api/behavior/analytics/trend?p1s=2026-06-01&p1e=2026-06-07&p2s=2026-06-08&p2e=2026-06-09
     */
    @GetMapping("/analytics/trend")
    public Result<Map<String, Object>> trend(
            @RequestParam String p1s, @RequestParam String p1e,
            @RequestParam String p2s, @RequestParam String p2e) {
        return Result.ok(analyzeService.getTrend(
                LocalDate.parse(p1s), LocalDate.parse(p1e),
                LocalDate.parse(p2s), LocalDate.parse(p2e)));
    }

    // ========== 点击流分析 ==========

    /**
     * 用户点击流序列
     * GET /api/behavior/clickstream?userId=1&date=2026-06-09&limit=50
     */
    @GetMapping("/clickstream")
    public Result<List<Map<String, Object>>> clickstream(
            @RequestParam Long userId,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "50") int limit) {
        LocalDate d = date != null ? LocalDate.parse(date) : null;
        return Result.ok(clickStreamService.getUserClickStream(userId, d, limit));
    }

    /**
     * 页面跳转路径 Top-N
     * GET /api/behavior/analytics/paths?date=2026-06-09&topN=10
     */
    @GetMapping("/analytics/paths")
    public Result<List<Map<String, Object>>> paths(
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "10") int topN) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return Result.ok(clickStreamService.getTopPaths(d, topN));
    }

    /**
     * 跳出率
     * GET /api/behavior/analytics/bounce-rate?date=2026-06-09
     */
    @GetMapping("/analytics/bounce-rate")
    public Result<Map<String, Object>> bounceRate(
            @RequestParam(required = false) String date) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return Result.ok(clickStreamService.getBounceRate(d));
    }

    /**
     * 页面平均停留时长
     * GET /api/behavior/analytics/dwell-time?date=2026-06-09
     */
    @GetMapping("/analytics/dwell-time")
    public Result<Map<String, Double>> dwellTime(
            @RequestParam(required = false) String date) {
        LocalDate d = date != null ? LocalDate.parse(date) : LocalDate.now();
        return Result.ok(clickStreamService.getAvgDwellTime(d));
    }

    // ========== 私有方法 ==========

    private LocalDateTime parseDateTime(String dateStr, boolean startOfDay) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            LocalDate d = LocalDate.parse(dateStr);
            return startOfDay ? d.atStartOfDay() : d.plusDays(1).atStartOfDay();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 兼容 behaviorType: "click"/"view" 字符串 或 1/2/3/4/5 整数
     */
    private UserBehavior buildBehavior(Map<String, Object> body) {
        UserBehavior b = new UserBehavior();
        if (body.containsKey("userId") && body.get("userId") != null) {
            b.setUserId(Long.valueOf(body.get("userId").toString()));
        }
        if (body.containsKey("itemId") && body.get("itemId") != null) {
            b.setItemId(Long.valueOf(body.get("itemId").toString()));
        }
        if (body.containsKey("behaviorType")) {
            b.setBehaviorType(parseBehaviorType(body.get("behaviorType")));
        }
        if (body.containsKey("pageType")) {
            b.setPageType(body.get("pageType").toString());
        }
        if (body.containsKey("sessionId")) {
            b.setSessionId(body.get("sessionId").toString());
        }
        if (body.containsKey("extra")) {
            b.setExtra(body.get("extra").toString());
        }
        return b;
    }

    private Integer parseBehaviorType(Object val) {
        if (val == null) return 2; // 默认点击
        String s = val.toString().toLowerCase().trim();
        return switch (s) {
            case "view", "1" -> 1;   // 曝光
            case "click", "2" -> 2; // 点击
            case "favorite", "3" -> 3; // 收藏
            case "cart", "4" -> 4;    // 加购
            case "purchase", "5" -> 5; // 购买
            default -> {
                try { yield Integer.parseInt(s); }
                catch (NumberFormatException e) { yield 2; }
            }
        };
    }
}
