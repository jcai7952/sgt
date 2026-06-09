package com.sgt.behavior.service;

import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 行为收集服务
 *
 * 面试亮点：高吞吐埋点收集系统
 * 1. 单条上报 + 批量上报双通道
 * 2. Redis 缓冲写（应对流量尖峰）
 * 3. 异步批量写 MySQL（减少 DB 压力）
 * 4. 前端 sendBeacon 异步上报不阻塞主流程
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BehaviorCollectService {

    private final UserBehaviorMapper behaviorMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /** 批量写入阈值 */
    private static final int BATCH_SIZE = 50;
    private static final String BUFFER_KEY = "behavior:buffer:";
    private static final int BUFFER_TTL_MIN = 30;

    /**
     * 单条行为收集（同步写 DB，适用于关键行为：购买、加购）
     */
    public UserBehavior collect(UserBehavior behavior) {
        if (behavior == null) return null;

        // 补全时间戳
        if (behavior.getTimestamp() == null) {
            behavior.setTimestamp(LocalDateTime.now());
        }

        // 关键行为直接写 DB
        if (isCriticalBehavior(behavior.getBehaviorType())) {
            behaviorMapper.insert(behavior);
            log.debug("关键行为已记录: userId={}, type={}, itemId={}",
                    behavior.getUserId(), behavior.getBehaviorType(), behavior.getItemId());
        } else {
            // 非关键行为入 Redis 缓冲
            addToBuffer(behavior);
        }

        return behavior;
    }

    /**
     * 批量行为收集
     */
    public int collectBatch(List<UserBehavior> behaviors) {
        if (behaviors == null || behaviors.isEmpty()) return 0;

        List<UserBehavior> critical = new ArrayList<>();
        List<UserBehavior> nonCritical = new ArrayList<>();

        for (UserBehavior b : behaviors) {
            if (b.getTimestamp() == null) b.setTimestamp(LocalDateTime.now());
            if (isCriticalBehavior(b.getBehaviorType())) {
                critical.add(b);
            } else {
                nonCritical.add(b);
            }
        }

        // 关键行为批量写 DB
        int count = 0;
        if (!critical.isEmpty()) {
            for (UserBehavior b : critical) {
                behaviorMapper.insert(b);
            }
            count += critical.size();
        }

        // 非关键行为入 Redis
        if (!nonCritical.isEmpty()) {
            for (UserBehavior b : nonCritical) {
                addToBuffer(b);
            }
            count += nonCritical.size();
        }

        log.info("批量行为收集完成: 关键={}, 非关键={}", critical.size(), nonCritical.size());
        return count;
    }

    /**
     * 异步从 Redis 缓冲刷新到 MySQL（定时任务触发）
     */
    public int flushBufferToDb(int maxFlush) {
        int total = 0;
        // 扫描所有用户的缓冲
        Set<String> keys = redisTemplate.keys(BUFFER_KEY + "*");
        if (keys == null || keys.isEmpty()) return 0;

        for (String key : keys) {
            if (total >= maxFlush) break;

            List<Object> items = redisTemplate.opsForList().range(key, 0, -1);
            if (items == null) continue;

            for (Object item : items) {
                if (item instanceof UserBehavior) {
                    UserBehavior b = (UserBehavior) item;
                    try {
                        behaviorMapper.insert(b);
                        total++;
                    } catch (Exception e) {
                        log.warn("缓冲刷库失败: userId={}", b.getUserId(), e);
                    }
                }
            }
            redisTemplate.delete(key);
        }

        if (total > 0) {
            log.info("Redis 缓冲刷库完成: {} 条", total);
        }
        return total;
    }

    /**
     * 查询用户历史行为
     */
    public List<UserBehavior> getUserBehaviors(Long userId, Integer behaviorType, int limit) {
        var wrapper = new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserBehavior>()
                .eq(UserBehavior::getUserId, userId)
                .orderByDesc(UserBehavior::getTimestamp);

        if (behaviorType != null) {
            wrapper.eq(UserBehavior::getBehaviorType, behaviorType);
        }

        wrapper.last("LIMIT " + limit);
        return behaviorMapper.selectList(wrapper);
    }

    /**
     * 查询某商品的行为统计（按类型聚合）
     */
    public Map<Integer, Long> getItemBehaviorStats(Long itemId) {
        Map<Integer, Long> stats = new LinkedHashMap<>();
        for (int type = 1; type <= 5; type++) {
            Long count = behaviorMapper.selectCount(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserBehavior>()
                            .eq(UserBehavior::getItemId, itemId)
                            .eq(UserBehavior::getBehaviorType, type));
            stats.put(type, count);
        }
        return stats;
    }

    // ========== 私有方法 ==========

    private boolean isCriticalBehavior(Integer type) {
        return type != null && (type == 5 || type == 4); // 购买 or 加购
    }

    private void addToBuffer(UserBehavior behavior) {
        String key = BUFFER_KEY + (behavior.getUserId() != null ? behavior.getUserId() : "anon");
        redisTemplate.opsForList().rightPush(key, behavior);
        redisTemplate.expire(key, BUFFER_TTL_MIN, TimeUnit.MINUTES);
    }
}
