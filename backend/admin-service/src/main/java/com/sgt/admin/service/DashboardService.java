package com.sgt.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.Product;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.ProductMapper;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 仪表盘数据服务
 *
 * 面试亮点：运营后台仪表盘
 * 1. 实时核心指标卡片
 * 2. 近 7/30 天趋势图数据
 * 3. Top-N 排行（商品、类目、广告）
 * 4. 环比/同比增长计算
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserBehaviorMapper behaviorMapper;
    private final AdMapper adMapper;
    private final ProductMapper productMapper;

    /**
     * 获取仪表盘概览数据
     */
    public Map<String, Object> getOverview() {
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);

        Map<String, Object> overview = new LinkedHashMap<>();

        // 今日核心指标
        Map<String, Object> todayMetrics = getDailyMetrics(today);
        Map<String, Object> yesterdayMetrics = getDailyMetrics(yesterday);

        overview.put("today", todayMetrics);
        overview.put("yesterday", yesterdayMetrics);

        // 环比
        Map<String, String> changes = new LinkedHashMap<>();
        for (String key : Arrays.asList("exposures", "clicks", "purchases", "ctr")) {
            double todayVal = toDouble(todayMetrics.get(key));
            double yesterdayVal = toDouble(yesterdayMetrics.get(key));
            if (yesterdayVal > 0) {
                double change = (todayVal - yesterdayVal) / yesterdayVal * 100;
                changes.put(key, String.format("%+.2f%%", change));
            } else {
                changes.put(key, "N/A");
            }
        }
        overview.put("dayOverDay", changes);

        // 系统统计
        Map<String, Object> sysStats = new LinkedHashMap<>();
        sysStats.put("totalProducts", productMapper.selectCount(null));
        sysStats.put("activeAds", adMapper.selectCount(
                new LambdaQueryWrapper<Ad>().eq(Ad::getStatus, 1)));
        overview.put("system", sysStats);

        return overview;
    }

    /**
     * 近 N 天趋势数据（供折线图/柱状图）
     */
    public List<Map<String, Object>> getTrend(int days) {
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            Map<String, Object> metrics = getDailyMetrics(date);
            metrics.put("date", date.format(DateTimeFormatter.ISO_DATE));
            trend.add(metrics);
        }

        return trend;
    }

    /**
     * 周同比趋势（每周一聚合）
     */
    public List<Map<String, Object>> getWeeklyTrend(int weeks) {
        List<Map<String, Object>> trend = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = weeks - 1; i >= 0; i--) {
            LocalDate weekStart = today.minusWeeks(i).with(DayOfWeek.MONDAY);
            LocalDate weekEnd = weekStart.plusDays(6);

            Map<String, Object> weekMetrics = getRangeMetrics(weekStart, weekEnd);
            weekMetrics.put("week", weekStart.format(DateTimeFormatter.ISO_DATE));
            trend.add(weekMetrics);
        }

        return trend;
    }

    /**
     * Top-N 商品排行（按行为加权分）
     */
    public List<Map<String, Object>> getTopProducts(int topN, String period) {
        LocalDateTime start = getPeriodStart(period);
        LocalDateTime end = LocalDateTime.now();

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .le(UserBehavior::getTimestamp, end));

        // 聚合加权分
        Map<Long, Double> scores = new LinkedHashMap<>();
        Map<Long, Long> counts = new LinkedHashMap<>();

        for (UserBehavior b : behaviors) {
            if (b.getItemId() == null) continue;
            double weight = behaviorWeight(b.getBehaviorType());
            scores.merge(b.getItemId(), weight, Double::sum);
            counts.merge(b.getItemId(), 1L, Long::sum);
        }

        return scores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topN)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("productId", e.getKey());
                    item.put("score", Math.round(e.getValue() * 100.0) / 100.0);
                    item.put("behaviors", counts.getOrDefault(e.getKey(), 0L));
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * Top-N 类目排行
     */
    public List<Map<String, Object>> getTopCategories(int topN, String period) {
        LocalDateTime start = getPeriodStart(period);
        LocalDateTime end = LocalDateTime.now();

        List<Product> products = productMapper.selectList(null);
        Map<Long, String> productCategory = products.stream()
                .collect(Collectors.toMap(Product::getId, p ->
                        p.getCategory() != null ? p.getCategory() : "未分类"));

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .le(UserBehavior::getTimestamp, end));

        Map<String, Long> catCounts = new LinkedHashMap<>();
        for (UserBehavior b : behaviors) {
            if (b.getItemId() == null) continue;
            String category = productCategory.getOrDefault(b.getItemId(), "未分类");
            catCounts.merge(category, 1L, Long::sum);
        }

        return catCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(topN)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("category", e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * 实时统计（最近 5 分钟）
     */
    public Map<String, Object> getRealtimeStats() {
        LocalDateTime fiveMinAgo = LocalDateTime.now().minusMinutes(5);
        LocalDateTime now = LocalDateTime.now();

        Map<String, Object> stats = new LinkedHashMap<>();

        long exposures = countByType(1, fiveMinAgo, now);
        long clicks = countByType(2, fiveMinAgo, now);
        long purchases = countByType(5, fiveMinAgo, now);

        stats.put("exposures", exposures);
        stats.put("clicks", clicks);
        stats.put("purchases", purchases);
        stats.put("qps", exposures / 300.0); // 平均 QPS

        return stats;
    }

    // ========== 工具方法 ==========

    private Map<String, Object> getDailyMetrics(LocalDate date) {
        return getRangeMetrics(date, date);
    }

    private Map<String, Object> getRangeMetrics(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        long exposures = countByType(1, start, end);
        long clicks = countByType(2, start, end);
        long favorites = countByType(3, start, end);
        long carts = countByType(4, start, end);
        long purchases = countByType(5, start, end);

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("exposures", exposures);
        metrics.put("clicks", clicks);
        metrics.put("favorites", favorites);
        metrics.put("carts", carts);
        metrics.put("purchases", purchases);

        if (exposures > 0) {
            metrics.put("ctr", BigDecimal.valueOf((double) clicks / exposures)
                    .setScale(6, RoundingMode.HALF_UP));
        } else {
            metrics.put("ctr", BigDecimal.ZERO);
        }

        if (clicks > 0) {
            metrics.put("cvr", BigDecimal.valueOf((double) purchases / clicks)
                    .setScale(6, RoundingMode.HALF_UP));
        } else {
            metrics.put("cvr", BigDecimal.ZERO);
        }

        return metrics;
    }

    private long countByType(int type, LocalDateTime start, LocalDateTime end) {
        return behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, type)
                        .ge(UserBehavior::getTimestamp, start)
                        .le(UserBehavior::getTimestamp, end));
    }

    private double behaviorWeight(Integer type) {
        if (type == null) return 1.0;
        switch (type) {
            case 5: return 5.0;
            case 4: return 4.0;
            case 3: return 3.0;
            case 2: return 2.0;
            default: return 1.0;
        }
    }

    private LocalDateTime getPeriodStart(String period) {
        if ("7d".equals(period)) return LocalDate.now().minusDays(7).atStartOfDay();
        if ("30d".equals(period)) return LocalDate.now().minusDays(30).atStartOfDay();
        if ("90d".equals(period)) return LocalDate.now().minusDays(90).atStartOfDay();
        return LocalDate.now().minusDays(7).atStartOfDay(); // 默认 7 天
    }

    private double toDouble(Object val) {
        if (val == null) return 0;
        if (val instanceof BigDecimal) return ((BigDecimal) val).doubleValue();
        if (val instanceof Number) return ((Number) val).doubleValue();
        return 0;
    }
}
