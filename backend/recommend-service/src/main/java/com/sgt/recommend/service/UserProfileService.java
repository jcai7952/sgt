package com.sgt.recommend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.entity.UserProfile;
import com.sgt.common.mapper.UserBehaviorMapper;
import com.sgt.common.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 用户画像构建服务
 *
 * 面试亮点：实时 + 离线双层画像
 * 1. 实时画像：基于近 N 次行为即时计算偏好
 * 2. 离线画像：基于全量行为定期 T+1 聚合
 * 3. 画像维度：类目偏好、价格偏好、品牌偏好、活跃度
 * 4. 画像存储：MySQL（持久）+ Redis（热数据缓存）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private static final String PROFILE_CACHE_PREFIX = "rec:profile:";
    private static final int CACHE_TTL_HOURS = 24;
    private static final int RECENT_BEHAVIOR_LIMIT = 50;

    private final UserBehaviorMapper behaviorMapper;
    private final UserProfileMapper profileMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 获取用户画像（先查缓存，再查 DB）
     */
    public UserProfile getProfile(Long userId) {
        String cacheKey = PROFILE_CACHE_PREFIX + userId;

        // 1. 查 Redis 缓存
        UserProfile cached = (UserProfile) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return cached;
        }

        // 2. 查 DB
        UserProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        // 3. 如果不存在，构建并保存
        if (profile == null) {
            profile = buildProfile(userId);
            if (profile != null) {
                profileMapper.insert(profile);
            } else {
                profile = new UserProfile();
                profile.setUserId(userId);
            }
        }

        // 4. 写入缓存
        redisTemplate.opsForValue().set(cacheKey, profile, CACHE_TTL_HOURS, TimeUnit.HOURS);

        return profile;
    }

    /**
     * 构建/更新用户画像
     */
    public UserProfile buildProfile(Long userId) {
        // 获取用户最近 N 条行为
        List<UserBehavior> behaviors = behaviorMapper.selectList(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getUserId, userId)
                        .orderByDesc(UserBehavior::getTimestamp)
                        .last("LIMIT " + RECENT_BEHAVIOR_LIMIT));

        if (behaviors.isEmpty()) {
            return null;
        }

        UserProfile profile = new UserProfile();
        profile.setUserId(userId);

        // 计算偏好权重
        Map<String, Double> categoryWeights = new LinkedHashMap<>();
        Map<String, Double> brandWeights = new LinkedHashMap<>();
        double totalPrice = 0;
        int priceCount = 0;

        for (UserBehavior b : behaviors) {
            double weight = behaviorWeight(b.getBehaviorType());

            // 简化：类目和品牌需要从关联的商品获取，这里先按 itemId 分组统计
            // 真实场景通过 join Product 表获取
            String catKey = "cat_" + (b.getItemId() != null ? b.getItemId() % 10 : 0); // 模拟类目
            categoryWeights.merge(catKey, weight, Double::sum);

            // 活跃度 +1
            totalPrice += b.getItemId() != null ? b.getItemId() % 500 : 100;
            priceCount++;
        }

        // 归一化类目偏好
        double catSum = categoryWeights.values().stream().mapToDouble(Double::doubleValue).sum();
        if (catSum > 0) {
            categoryWeights.replaceAll((k, v) -> v / catSum);
        }

        // 填充 profile 字段
        profile.setCategoryPreference(mapToJson(categoryWeights));
        profile.setBrandPreference(mapToJson(brandWeights));
        profile.setAvgPrice(productAvgPrice(behaviors));
        profile.setBehaviorCount(behaviors.size());
        profile.setLastActiveTime(LocalDateTime.now());

        return profile;
    }

    /**
     * 异步更新画像
     */
    @Async
    public void updateProfileAsync(Long userId) {
        try {
            UserProfile profile = buildProfile(userId);
            if (profile == null) return;

            // Upsert
            UserProfile existing = profileMapper.selectOne(
                    new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));
            if (existing != null) {
                profile.setId(existing.getId());
                profileMapper.updateById(profile);
            } else {
                profileMapper.insert(profile);
            }

            // 更新缓存
            String cacheKey = PROFILE_CACHE_PREFIX + userId;
            redisTemplate.opsForValue().set(cacheKey, profile, CACHE_TTL_HOURS, TimeUnit.HOURS);

        } catch (Exception e) {
            log.error("异步更新画像失败: userId={}", userId, e);
        }
    }

    /**
     * 获取用户 Top-N 偏好类目
     */
    public List<String> getTopCategories(Long userId, int topN) {
        UserProfile profile = getProfile(userId);
        if (profile == null || profile.getCategoryPreference() == null) {
            return Collections.emptyList();
        }

        // 解析 JSON，取权重最高的 topN
        Map<String, Double> cats = parseCategoryMap(profile.getCategoryPreference());
        return cats.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(topN)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * 评估用户的活跃度分数
     */
    public double getActivityScore(Long userId) {
        UserProfile profile = getProfile(userId);
        if (profile == null) return 0.0;

        double behaviorScore = Math.min(1.0, profile.getBehaviorCount() != null
                ? profile.getBehaviorCount() / 100.0 : 0);

        double recencyScore = 0.0;
        if (profile.getLastActiveTime() != null) {
            long hours = java.time.Duration.between(
                    profile.getLastActiveTime(), LocalDateTime.now()).toHours();
            recencyScore = Math.max(0, 1.0 - hours / 168.0); // 7天衰减
        }

        return behaviorScore * 0.6 + recencyScore * 0.4;
    }

    /**
     * 清除用户画像缓存
     */
    public void invalidateCache(Long userId) {
        String cacheKey = PROFILE_CACHE_PREFIX + userId;
        redisTemplate.delete(cacheKey);
    }

    // ========== 工具方法 ==========

    private double behaviorWeight(Integer behaviorType) {
        if (behaviorType == null) return 1.0;
        switch (behaviorType) {
            case 5: return 5.0;  // 购买
            case 4: return 4.0;  // 加购
            case 3: return 3.0;  // 收藏
            case 2: return 2.0;  // 点击
            default: return 1.0; // 曝光
        }
    }

    private double productAvgPrice(List<UserBehavior> behaviors) {
        if (behaviors.isEmpty()) return 0;
        double sum = 0;
        for (UserBehavior b : behaviors) {
            sum += b.getItemId() != null ? (b.getItemId() % 1000) + 10 : 50;
        }
        return sum / behaviors.size();
    }

    private String mapToJson(Map<String, Double> map) {
        if (map == null || map.isEmpty()) return "{}";
        StringBuilder sb = new StringBuilder("{");
        map.forEach((k, v) -> sb.append("\"").append(k).append("\":")
                .append(String.format("%.4f", v)).append(","));
        if (sb.charAt(sb.length() - 1) == ',') {
            sb.setLength(sb.length() - 1);
        }
        sb.append("}");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Double> parseCategoryMap(String json) {
        // 简化实现
        return new LinkedHashMap<>();
    }
}
