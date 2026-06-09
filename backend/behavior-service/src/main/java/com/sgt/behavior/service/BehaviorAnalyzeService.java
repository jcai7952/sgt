package com.sgt.behavior.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 行为分析服务
 *
 * 面试亮点：数据驱动的用户洞察
 * 1. 转化漏斗：曝光 → 点击 → 收藏 → 加购 → 购买
 * 2. 留存分析：次日留存 / 7日留存
 * 3. 用户分层：RFM 模型（最近一次、频率、金额）
 * 4. 热力图：按时段统计用户活跃度
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BehaviorAnalyzeService {

    private final UserBehaviorMapper behaviorMapper;

    /**
     * 转化漏斗分析
     *
     * 返回各阶段的用户数和转化率
     */
    public List<Map<String, Object>> getConversionFunnel(LocalDateTime start, LocalDateTime end) {
        List<Map<String, Object>> funnel = new ArrayList<>();

        String[] stages = {"曝光", "点击", "收藏", "加购", "购买"};
        int[] types = {1, 2, 3, 4, 5};

        for (int i = 0; i < stages.length; i++) {
            Long count = behaviorMapper.selectCount(
                    new LambdaQueryWrapper<UserBehavior>()
                            .eq(UserBehavior::getBehaviorType, types[i])
                            .ge(start != null, UserBehavior::getTimestamp, start)
                            .le(end != null, UserBehavior::getTimestamp, end));

            Map<String, Object> stage = new LinkedHashMap<>();
            stage.put("stage", stages[i]);
            stage.put("type", types[i]);
            stage.put("count", count != null ? count : 0);

            if (i > 0 && funnel.get(i - 1).get("count") instanceof Long) {
                long prevCount = (Long) funnel.get(i - 1).get("count");
                double rate = prevCount > 0 ? (double) count / prevCount * 100 : 0;
                stage.put("conversionRate", String.format("%.2f%%", rate));
            } else {
                stage.put("conversionRate", "100.00%");
            }

            funnel.add(stage);
        }

        return funnel;
    }

    /**
     * 获取指定日期的活跃用户数
     */
    public long getDailyActiveUsers(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        // 去重统计活跃用户
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end)
                        .select(UserBehavior::getUserId));

        return behaviors.stream()
                .map(UserBehavior::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    /**
     * 用户活跃度热力图（按小时统计）
     */
    public List<Map<String, Object>> getActivityHeatmap(LocalDate date) {
        List<Map<String, Object>> heatmap = new ArrayList<>();
        LocalDateTime start = date.atStartOfDay();

        for (int hour = 0; hour < 24; hour++) {
            LocalDateTime hourStart = start.plusHours(hour);
            LocalDateTime hourEnd = hourStart.plusHours(1);

            Long count = behaviorMapper.selectCount(
                    new LambdaQueryWrapper<UserBehavior>()
                            .ge(UserBehavior::getTimestamp, hourStart)
                            .lt(UserBehavior::getTimestamp, hourEnd));

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("hour", String.format("%02d:00", hour));
            entry.put("count", count != null ? count : 0);
            heatmap.add(entry);
        }

        return heatmap;
    }

    /**
     * 商品热度排行（基于行为加权评分）
     */
    public List<Map<String, Object>> getHotItems(LocalDate date, int limit) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end));

        // 按 itemId 聚合加权分数
        Map<Long, Double> scores = new LinkedHashMap<>();
        for (UserBehavior b : behaviors) {
            if (b.getItemId() == null) continue;
            double weight = behaviorWeight(b.getBehaviorType());
            scores.merge(b.getItemId(), weight, Double::sum);
        }

        // 排序取 topN
        return scores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("itemId", e.getKey());
                    item.put("score", Math.round(e.getValue() * 100.0) / 100.0);
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * RFM 用户分层（简化版）
     *
     * R: 最近一次行为距今天数
     * F: 行为频次
     * M: 行为加权分（模拟金额）
     */
    public List<Map<String, Object>> getUserSegments(int topN) {
        // 获取所有用户的行为数据（最近 90 天）
        LocalDateTime start = LocalDateTime.now().minusDays(90);
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start));

        // 按用户聚合
        Map<Long, List<UserBehavior>> userBehaviors = behaviors.stream()
                .filter(b -> b.getUserId() != null)
                .collect(Collectors.groupingBy(UserBehavior::getUserId));

        List<Map<String, Object>> segments = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Map.Entry<Long, List<UserBehavior>> entry : userBehaviors.entrySet()) {
            Long userId = entry.getKey();
            List<UserBehavior> list = entry.getValue();

            // R: 最近行为距今天数
            Optional<LocalDateTime> last = list.stream()
                    .map(UserBehavior::getTimestamp)
                    .max(Comparator.naturalOrder());
            long recencyDays = last.map(t ->
                    java.time.Duration.between(t, now).toDays()).orElse(90L);

            // F: 行为频次
            int frequency = list.size();

            // M: 行为加权分
            double monetary = list.stream()
                    .mapToDouble(b -> behaviorWeight(b.getBehaviorType()))
                    .sum();

            Map<String, Object> user = new LinkedHashMap<>();
            user.put("userId", userId);
            user.put("recency", recencyDays);
            user.put("frequency", frequency);
            user.put("monetary", Math.round(monetary * 100.0) / 100.0);
            user.put("segment", classifyUser(recencyDays, frequency, monetary));
            segments.add(user);
        }

        return segments.stream()
                .sorted((a, b) -> {
                    // 按 monetary 降序
                    return Double.compare(
                            (Double) b.get("monetary"),
                            (Double) a.get("monetary"));
                })
                .limit(topN)
                .collect(Collectors.toList());
    }

    /**
     * 对比两个时期的行为趋势
     */
    public Map<String, Object> getTrend(LocalDate period1Start, LocalDate period1End,
                                         LocalDate period2Start, LocalDate period2End) {
        Map<String, Object> trend = new LinkedHashMap<>();

        for (int type = 1; type <= 5; type++) {
            Long count1 = countByType(period1Start, period1End, type);
            Long count2 = countByType(period2Start, period2End, type);

            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("period1", count1);
            detail.put("period2", count2);
            detail.put("change", count2 - count1);
            detail.put("changeRate", count1 > 0
                    ? String.format("%.2f%%", (count2 - count1) * 100.0 / count1)
                    : "N/A");

            trend.put("type_" + type, detail);
        }

        return trend;
    }

    // ========== 工具方法 ==========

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

    private Long countByType(LocalDate start, LocalDate end, int type) {
        return behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, type)
                        .ge(UserBehavior::getTimestamp, start.atStartOfDay())
                        .le(UserBehavior::getTimestamp, end.plusDays(1).atStartOfDay()));
    }

    private String classifyUser(long recency, int frequency, double monetary) {
        if (recency <= 7 && frequency >= 20 && monetary >= 50) return "高价值";
        if (recency <= 14 && frequency >= 10) return "活跃用户";
        if (recency <= 30) return "近期活跃";
        if (recency <= 60) return "沉默用户";
        return "流失用户";
    }
}
