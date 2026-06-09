package com.sgt.behavior.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 曝光日志服务
 *
 * 面试亮点：广告/内容曝光追踪
 * 1. 曝光去重：相同用户-物品-N分钟内的重复曝光过滤
 * 2. 曝光频控：单日单物品最大曝光次数限制
 * 3. 曝光转化率：曝光 → 点击 → 购买各环节转化
 * 4. 实时曝光计数：Redis 原子计数
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExposureLogService {

    private static final String EXPOSURE_COUNT_PREFIX = "exp:cnt:";
    private static final String EXPOSURE_USER_PREFIX = "exp:user:";
    private static final int MAX_EXPOSURE_PER_DAY = 10;     // 单物品单用户单日最大曝光
    private static final int EXPOSURE_DEDUP_MIN = 30;       // 曝光去重窗口
    private static final int TTL_SECONDS = 24 * 3600;

    private final UserBehaviorMapper behaviorMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 记录曝光事件
     */
    public void logExposure(Long userId, Long itemId, String pageType, String sessionId) {
        if (userId == null || itemId == null) return;

        // 1. 去重检查
        if (!shouldRecord(userId, itemId)) {
            return;
        }

        // 2. Redis 计数
        incrementExposureCounter(itemId);
        incrementUserCounter(userId, itemId);

        // 3. 持久化到 MySQL
        UserBehavior behavior = new UserBehavior();
        behavior.setUserId(userId);
        behavior.setItemId(itemId);
        behavior.setBehaviorType(1); // 曝光
        behavior.setPageType(pageType);
        behavior.setSessionId(sessionId);
        behavior.setTimestamp(LocalDateTime.now());

        behaviorMapper.insert(behavior);
    }

    /**
     * 批量曝光记录
     */
    public void logExposureBatch(List<Long> itemIds, Long userId, String pageType) {
        if (itemIds == null || itemIds.isEmpty()) return;

        for (Long itemId : itemIds) {
            logExposure(userId, itemId, pageType, null);
        }
    }

    /**
     * 获取物品的曝光量
     */
    public long getExposureCount(Long itemId) {
        String key = EXPOSURE_COUNT_PREFIX + itemId;
        Long count = (Long) redisTemplate.opsForValue().get(key);
        return count != null ? count : 0;
    }

    /**
     * 批量获取曝光量
     */
    public Map<Long, Long> getExposureCounts(List<Long> itemIds) {
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long id : itemIds) {
            result.put(id, getExposureCount(id));
        }
        return result;
    }

    /**
     * 获取今日曝光排行 Top-N
     */
    public List<Map<String, Object>> getTopExposureItems(LocalDate date, int topN) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        List<UserBehavior> exposures = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, 1)
                        .ge(UserBehavior::getTimestamp, start)
                        .lt(UserBehavior::getTimestamp, end));

        // 聚合统计
        Map<Long, Long> countMap = exposures.stream()
                .filter(b -> b.getItemId() != null)
                .collect(Collectors.groupingBy(UserBehavior::getItemId, Collectors.counting()));

        return countMap.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(topN)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("itemId", e.getKey());
                    item.put("exposureCount", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /**
     * 曝光转化率分析
     *
     * 曝光 -> 点击转化率
     * 点击 -> 加购转化率
     * 加购 -> 购买转化率
     */
    public Map<String, Object> getConversionRate(Long itemId, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();

        Map<String, Object> result = new LinkedHashMap<>();

        for (int type = 1; type <= 5; type++) {
            Long count = behaviorMapper.selectCount(
                    new LambdaQueryWrapper<UserBehavior>()
                            .eq(UserBehavior::getItemId, itemId)
                            .eq(UserBehavior::getBehaviorType, type)
                            .ge(UserBehavior::getTimestamp, start)
                            .lt(UserBehavior::getTimestamp, end));
            result.put(behaviorTypeName(type), count != null ? count : 0);
        }

        // 计算转化率
        long exp = (long) result.getOrDefault("曝光", 0L);
        long click = (long) result.getOrDefault("点击", 0L);
        long cart = (long) result.getOrDefault("加购", 0L);
        long purchase = (long) result.getOrDefault("购买", 0L);

        result.put("expToClick", calcRate(exp, click));
        result.put("clickToCart", calcRate(click, cart));
        result.put("cartToPurchase", calcRate(cart, purchase));
        result.put("expToPurchase", calcRate(exp, purchase));

        return result;
    }

    /**
     * 清除过期曝光记录
     */
    public int cleanExpiredExposures() {
        Set<String> keys = redisTemplate.keys(EXPOSURE_COUNT_PREFIX + "*");
        int count = 0;
        if (keys != null) {
            for (String key : keys) {
                redisTemplate.delete(key);
                count++;
            }
        }
        keys = redisTemplate.keys(EXPOSURE_USER_PREFIX + "*");
        if (keys != null) {
            for (String key : keys) {
                redisTemplate.delete(key);
                count++;
            }
        }
        log.info("清理曝光缓存: {} 条", count);
        return count;
    }

    // ========== 私有方法 ==========

    private boolean shouldRecord(Long userId, Long itemId) {
        // 频控：单日最多曝光次数
        String userKey = EXPOSURE_USER_PREFIX + userId + ":" + itemId;
        Long userCount = (Long) redisTemplate.opsForValue().get(userKey);
        if (userCount != null && userCount >= MAX_EXPOSURE_PER_DAY) {
            return false;
        }

        // 去重窗口
        String dedupKey = "exp:dedup:" + userId + ":" + itemId;
        Boolean exists = redisTemplate.hasKey(dedupKey);
        if (Boolean.TRUE.equals(exists)) {
            return false;
        }
        redisTemplate.opsForValue().set(dedupKey, "1", EXPOSURE_DEDUP_MIN, TimeUnit.MINUTES);

        return true;
    }

    private void incrementExposureCounter(Long itemId) {
        String key = EXPOSURE_COUNT_PREFIX + itemId;
        Long count = redisTemplate.opsForValue().increment(key, 1);
        if (count != null && count == 1) {
            redisTemplate.expire(key, TTL_SECONDS, TimeUnit.SECONDS);
        }
    }

    private void incrementUserCounter(Long userId, Long itemId) {
        String key = EXPOSURE_USER_PREFIX + userId + ":" + itemId;
        Long count = redisTemplate.opsForValue().increment(key, 1);
        if (count != null && count == 1) {
            redisTemplate.expire(key, TTL_SECONDS, TimeUnit.SECONDS);
        }
    }

    private String calcRate(long from, long to) {
        if (from == 0) return "0.00%";
        return String.format("%.2f%%", to * 100.0 / from);
    }

    private String behaviorTypeName(Integer type) {
        if (type == null) return "未知";
        switch (type) {
            case 1: return "曝光";
            case 2: return "点击";
            case 3: return "收藏";
            case 4: return "加购";
            case 5: return "购买";
            default: return "未知";
        }
    }
}
