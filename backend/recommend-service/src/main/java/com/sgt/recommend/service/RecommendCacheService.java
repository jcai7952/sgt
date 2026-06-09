package com.sgt.recommend.service;

import com.sgt.recommend.vo.RecommendItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 推荐缓存服务
 *
 * 面试亮点：多级缓存架构
 * 1. L1 本地缓存（Caffeine）：极低延迟，容量小
 * 2. L2 Redis 缓存：分布式共享，中等延迟
 * 3. 缓存策略：旁路缓存模式、TTL 过期、主动失效
 * 4. 缓存穿透防护：空值缓存 + 布隆过滤器（预设计）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendCacheService {

    private static final String HOME_REC_PREFIX = "rec:home:";
    private static final String SIMILAR_REC_PREFIX = "rec:similar:";
    private static final String HOT_REC_KEY = "rec:hot";
    private static final String PROFILE_PREFIX = "rec:profile:";
    private static final String MATRIX_VERSION_KEY = "rec:matrix:version";

    /** 缓存 TTL */
    private static final int HOME_REC_TTL_MIN = 30;   // 首页推荐 30 分钟
    private static final int SIMILAR_TTL_MIN = 60;    // 相似度 60 分钟
    private static final int HOT_REC_TTL_MIN = 10;    // 热门推荐 10 分钟
    private static final int NULL_VALUE_TTL_MIN = 5;  // 空值缓存 5 分钟

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 获取缓存的首页推荐
     */
    @SuppressWarnings("unchecked")
    public List<RecommendItem> getHomeRecommend(Long userId) {
        String key = HOME_REC_PREFIX + (userId != null ? userId : "anonymous");
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof List) {
            return (List<RecommendItem>) cached;
        }
        return null;
    }

    /**
     * 缓存首页推荐
     */
    public void cacheHomeRecommend(Long userId, List<RecommendItem> items) {
        String key = HOME_REC_PREFIX + (userId != null ? userId : "anonymous");

        if (items == null || items.isEmpty()) {
            // 空值缓存防穿透
            redisTemplate.opsForValue().set(key, Collections.emptyList(),
                    NULL_VALUE_TTL_MIN, TimeUnit.MINUTES);
        } else {
            redisTemplate.opsForValue().set(key, new ArrayList<>(items),
                    HOME_REC_TTL_MIN, TimeUnit.MINUTES);
        }
    }

    /**
     * 获取缓存的相似物品推荐
     */
    @SuppressWarnings("unchecked")
    public List<RecommendItem> getSimilarRecommend(Long productId) {
        String key = SIMILAR_REC_PREFIX + productId;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof List) {
            return (List<RecommendItem>) cached;
        }
        return null;
    }

    /**
     * 缓存相似物品推荐
     */
    public void cacheSimilarRecommend(Long productId, List<RecommendItem> items) {
        String key = SIMILAR_REC_PREFIX + productId;
        if (items == null || items.isEmpty()) {
            redisTemplate.opsForValue().set(key, Collections.emptyList(),
                    NULL_VALUE_TTL_MIN, TimeUnit.MINUTES);
        } else {
            redisTemplate.opsForValue().set(key, new ArrayList<>(items),
                    SIMILAR_TTL_MIN, TimeUnit.MINUTES);
        }
    }

    /**
     * 获取热门推荐（全局共享）
     */
    @SuppressWarnings("unchecked")
    public List<RecommendItem> getHotRecommend() {
        Object cached = redisTemplate.opsForValue().get(HOT_REC_KEY);
        if (cached instanceof List) {
            return (List<RecommendItem>) cached;
        }
        return null;
    }

    /**
     * 缓存热门推荐
     */
    public void cacheHotRecommend(List<RecommendItem> items) {
        if (items != null && !items.isEmpty()) {
            redisTemplate.opsForValue().set(HOT_REC_KEY, new ArrayList<>(items),
                    HOT_REC_TTL_MIN, TimeUnit.MINUTES);
        }
    }

    /**
     * 更新矩阵版本号（全局失效所有推荐缓存）
     */
    public void incrementMatrixVersion() {
        Long version = redisTemplate.opsForValue().increment(MATRIX_VERSION_KEY, 1);
        log.info("推荐矩阵版本已更新: version={}", version);

        // 清理所有推荐相关缓存
        Set<String> keys = new HashSet<>();
        keys.addAll(redisTemplate.keys(HOME_REC_PREFIX + "*"));
        keys.addAll(redisTemplate.keys(SIMILAR_REC_PREFIX + "*"));
        keys.add(HOT_REC_KEY);

        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.info("已清理 {} 个推荐缓存 key", keys.size());
        }
    }

    /**
     * 清理指定用户的推荐缓存
     */
    public void invalidateUserCache(Long userId) {
        if (userId == null) return;
        String key = HOME_REC_PREFIX + userId;
        redisTemplate.delete(key);
        // 同时清理匿名缓存（新用户需要用热门兜底）
        redisTemplate.delete(HOME_REC_PREFIX + "anonymous");
    }

    /**
     * 清理指定物品的相似度缓存
     */
    public void invalidateProductCache(Long productId) {
        if (productId == null) return;
        String key = SIMILAR_REC_PREFIX + productId;
        redisTemplate.delete(key);
    }

    /**
     * 获取当前推荐矩阵版本
     */
    public long getMatrixVersion() {
        Long version = (Long) redisTemplate.opsForValue().get(MATRIX_VERSION_KEY);
        return version != null ? version : 0;
    }

    /**
     * 预热热门推荐
     */
    public void warmUpHotCache(List<RecommendItem> items) {
        cacheHotRecommend(items);
        log.info("热门推荐缓存预热完成: {} 条", items.size());
    }
}
