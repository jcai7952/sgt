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
 * 点击流分析服务
 *
 * 面试亮点：基于点击流的行为序列挖掘
 * 1. 页面路径分析：用户在页面间的跳转路径
 * 2. 跳出率计算：只浏览一个页面就离开的比例
 * 3. 停留时长估算：基于行为时间戳差异
 * 4. 路径 Sankey 数据输出（供前端可视化）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClickStreamService {

    private final UserBehaviorMapper behaviorMapper;

    /**
     * 获取用户的点击流序列
     */
    public List<Map<String, Object>> getUserClickStream(Long userId, LocalDate date, int limit) {
        LocalDateTime start = date != null ? date.atStartOfDay() : LocalDateTime.now().minusDays(7).withHour(0);
        LocalDateTime end = date != null
                ? date.plusDays(1).atStartOfDay()
                : LocalDateTime.now();

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getUserId, userId)
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end)
                        .orderByAsc(UserBehavior::getTimestamp)
                        .last("LIMIT " + limit));

        return behaviors.stream().map(b -> {
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("timestamp", b.getTimestamp() != null ? b.getTimestamp().toString() : null);
            step.put("itemId", b.getItemId());
            step.put("behaviorType", behaviorTypeName(b.getBehaviorType()));
            step.put("pageType", b.getPageType());
            step.put("sessionId", b.getSessionId());
            return step;
        }).collect(Collectors.toList());
    }

    /**
     * 页面路径分析（Top-N 路径）
     *
     * 统计用户从一个页面到另一个页面的跳转频次
     */
    public List<Map<String, Object>> getTopPaths(LocalDate date, int topN) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        // 获取当天所有行为，按用户+时间排序
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end)
                        .orderByAsc(UserBehavior::getUserId)
                        .orderByAsc(UserBehavior::getTimestamp));

        // 按用户分组
        Map<Long, List<UserBehavior>> grouped = behaviors.stream()
                .filter(b -> b.getUserId() != null && b.getPageType() != null)
                .collect(Collectors.groupingBy(UserBehavior::getUserId));

        // 统计路径频次
        Map<String, Integer> pathCount = new LinkedHashMap<>();
        for (List<UserBehavior> userStream : grouped.values()) {
            for (int i = 0; i < userStream.size() - 1; i++) {
                String from = userStream.get(i).getPageType();
                String to = userStream.get(i + 1).getPageType();
                if (from != null && to != null) {
                    String path = from + " -> " + to;
                    pathCount.merge(path, 1, Integer::sum);
                }
            }
        }

        return pathCount.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(topN)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("path", e.getKey());
                    item.put("count", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * 跳出率分析
     *
     * 跳出 = 一个会话中只有一个页面浏览
     */
    public Map<String, Object> getBounceRate(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end));

        // 按 sessionId 分组（null 视为独立会话）
        Map<Object, List<UserBehavior>> sessions = behaviors.stream()
                .collect(Collectors.groupingBy(b ->
                        b.getSessionId() != null ? b.getSessionId() : UUID.randomUUID()));

        long totalSessions = sessions.size();
        long bounceSessions = sessions.values().stream()
                .filter(s -> s.size() == 1)
                .count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSessions", totalSessions);
        result.put("bounceSessions", bounceSessions);
        result.put("bounceRate", totalSessions > 0
                ? String.format("%.2f%%", bounceSessions * 100.0 / totalSessions)
                : "0.00%");

        return result;
    }

    /**
     * 估算页面平均停留时长
     */
    public Map<String, Double> getAvgDwellTime(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end)
                        .orderByAsc(UserBehavior::getUserId)
                        .orderByAsc(UserBehavior::getTimestamp));

        // 按页面类型统计停留时长
        Map<String, List<Long>> dwellTimes = new LinkedHashMap<>();

        for (int i = 0; i < behaviors.size() - 1; i++) {
            UserBehavior curr = behaviors.get(i);
            UserBehavior next = behaviors.get(i + 1);

            // 同一用户，且 pageType 非空
            if (curr.getUserId() != null && curr.getUserId().equals(next.getUserId())
                    && curr.getPageType() != null && curr.getTimestamp() != null
                    && next.getTimestamp() != null) {

                long dwell = java.time.Duration.between(
                        curr.getTimestamp(), next.getTimestamp()).toSeconds();

                // 超过 30 分钟视为中断
                if (dwell > 0 && dwell < 1800) {
                    dwellTimes.computeIfAbsent(curr.getPageType(), k -> new ArrayList<>()).add(dwell);
                }
            }
        }

        Map<String, Double> avgDwell = new LinkedHashMap<>();
        for (Map.Entry<String, List<Long>> entry : dwellTimes.entrySet()) {
            double avg = entry.getValue().stream().mapToLong(Long::longValue).average().orElse(0);
            avgDwell.put(entry.getKey(), Math.round(avg * 10.0) / 10.0);
        }

        return avgDwell;
    }

    /**
     * 获取用户的最常见行为序列模式
     */
    public List<String> getCommonPatterns(Long userId, int maxLength) {
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getUserId, userId)
                        .orderByAsc(UserBehavior::getTimestamp)
                        .last("LIMIT 200"));

        List<String> patterns = new ArrayList<>();
        for (int i = 0; i < behaviors.size(); i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < maxLength && i + j < behaviors.size(); j++) {
                if (j > 0) sb.append(" -> ");
                Integer type = behaviors.get(i + j).getBehaviorType();
                sb.append(behaviorTypeName(type));
            }
            patterns.add(sb.toString());
        }

        return patterns.stream()
                .collect(Collectors.groupingBy(p -> p, Collectors.counting()))
                .entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(10)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    // ========== 工具方法 ==========

    private String behaviorTypeName(Integer type) {
        if (type == null) return "未知";
        switch (type) {
            case 1: return "曝光";
            case 2: return "点击";
            case 3: return "收藏";
            case 4: return "加购";
            case 5: return "购买";
            default: return "未知(" + type + ")";
        }
    }
}
