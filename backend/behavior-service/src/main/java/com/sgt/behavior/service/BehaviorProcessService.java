package com.sgt.behavior.service;

import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 行为预处理/清洗服务
 *
 * 面试亮点：数据质量保障
 * 1. 去重：相同用户-物品-行为类型在时间窗口内去重
 * 2. 异常检测：刷量行为、机器人流量识别
 * 3. 数据归一化：行为权重映射（曝光→点击→收藏→加购→购买）
 * 4. 会话切分：按 session 或 30min 无操作切分为会话
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BehaviorProcessService {

    private static final String DEDUP_PREFIX = "bhv:dedup:";
    private static final int DEDUP_WINDOW_MIN = 10;          // 去重窗口 10 分钟
    private static final int SESSION_TIMEOUT_MIN = 30;       // 会话超时 30 分钟
    private static final int BOT_THRESHOLD = 500;            // 单用户每秒行为超过此数视为机器人

    private final UserBehaviorMapper behaviorMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 行为去重
     * @return true = 新行为, false = 重复
     */
    public boolean isDuplicate(Long userId, Long itemId, Integer behaviorType) {
        if (userId == null || itemId == null) return false;

        String key = DEDUP_PREFIX + userId + ":" + itemId + ":" + behaviorType;
        Boolean exists = redisTemplate.hasKey(key);
        if (Boolean.TRUE.equals(exists)) {
            return true;
        }
        redisTemplate.opsForValue().set(key, "1", DEDUP_WINDOW_MIN, TimeUnit.MINUTES);
        return false;
    }

    /**
     * 行为权重映射
     */
    public double behaviorToWeight(Integer behaviorType) {
        if (behaviorType == null) return 1.0;
        switch (behaviorType) {
            case 5: return 5.0;   // 购买 - 最高权重
            case 4: return 4.0;   // 加购
            case 3: return 3.0;   // 收藏
            case 2: return 2.0;   // 点击
            case 1: return 1.0;   // 曝光
            default: return 1.0;
        }
    }

    /**
     * 判断是否为机器人流量
     */
    public boolean isBotTraffic(Long userId, LocalDateTime timestamp) {
        if (userId == null) return false;

        // 统计最近 1 秒内的行为数
        String key = "bhv:rate:" + userId;
        Long count = redisTemplate.opsForValue()
                .increment(key, 1);
        if (count != null && count == 1) {
            redisTemplate.expire(key, 1, TimeUnit.SECONDS);
        }

        return count != null && count > BOT_THRESHOLD;
    }

    /**
     * 会话切分
     *
     * 规则：30 分钟内无操作视为新会话开始
     */
    public List<List<UserBehavior>> splitIntoSessions(List<UserBehavior> behaviors) {
        if (behaviors == null || behaviors.isEmpty()) {
            return Collections.emptyList();
        }

        // 按时间排序
        behaviors.sort(Comparator.comparing(UserBehavior::getTimestamp));

        List<List<UserBehavior>> sessions = new ArrayList<>();
        List<UserBehavior> current = new ArrayList<>();

        for (UserBehavior b : behaviors) {
            if (current.isEmpty()) {
                current.add(b);
            } else {
                UserBehavior last = current.get(current.size() - 1);
                long diff = java.time.Duration.between(
                        last.getTimestamp(), b.getTimestamp()).toMinutes();

                if (diff > SESSION_TIMEOUT_MIN) {
                    sessions.add(new ArrayList<>(current));
                    current.clear();
                }
                current.add(b);
            }
        }
        if (!current.isEmpty()) {
            sessions.add(current);
        }

        log.debug("会话切分完成: {} 条行为 -> {} 个会话", behaviors.size(), sessions.size());
        return sessions;
    }

    /**
     * 行为聚合去重（按 用户+物品 维度去重，保留最高权重行为）
     */
    public List<UserBehavior> dedupByUserItem(List<UserBehavior> behaviors) {
        Map<String, UserBehavior> dedup = new LinkedHashMap<>();

        for (UserBehavior b : behaviors) {
            String key = b.getUserId() + ":" + b.getItemId();
            UserBehavior existing = dedup.get(key);
            if (existing == null || behaviorToWeight(b.getBehaviorType()) > behaviorToWeight(existing.getBehaviorType())) {
                dedup.put(key, b);
            }
        }

        return new ArrayList<>(dedup.values());
    }

    /**
     * 过滤异常行为（同一用户对同一物品短时间大量重复操作）
     */
    public List<UserBehavior> filterAbnormal(List<UserBehavior> behaviors) {
        // 按用户分组
        Map<Long, List<UserBehavior>> grouped = behaviors.stream()
                .collect(Collectors.groupingBy(UserBehavior::getUserId));

        List<UserBehavior> filtered = new ArrayList<>();
        for (Map.Entry<Long, List<UserBehavior>> entry : grouped.entrySet()) {
            Long userId = entry.getKey();
            List<UserBehavior> userBehaviors = entry.getValue();

            // 对每个用户-物品对计数
            Map<String, Integer> freqMap = new HashMap<>();
            for (UserBehavior b : userBehaviors) {
                String key = b.getItemId() + ":" + b.getBehaviorType();
                freqMap.merge(key, 1, Integer::sum);
            }

            int threshold = 20; // 同一用户-物品-行为类型超过 20 次视为异常
            for (UserBehavior b : userBehaviors) {
                String key = b.getItemId() + ":" + b.getBehaviorType();
                if (freqMap.getOrDefault(key, 0) <= threshold) {
                    filtered.add(b);
                }
            }
        }

        int removed = behaviors.size() - filtered.size();
        if (removed > 0) {
            log.info("异常行为过滤: {} -> {} (过滤 {} 条)", behaviors.size(), filtered.size(), removed);
        }

        return filtered;
    }
}
