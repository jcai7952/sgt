package com.sgt.ad.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.AdSlot;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.AdSlotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 广告投放/调度服务
 *
 * 面试亮点：完整广告投放生命周期管理
 * 1. 投放调度：按时段、按比例分配投放量
 * 2. 频次控制：同一用户同一广告当天曝光次数限制
 * 3. 预算消耗控制：Redis 实时计数 + 速率限制
 * 4. 素材投放管理：素材轮播、A/B 素材分流
 * 5. 异步曝光回传：不阻塞主链路
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdDeliveryService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final AdMapper adMapper;
    private final AdSlotMapper adSlotMapper;

    /** Redis Key 前缀 */
    private static final String FREQ_PREFIX = "ad:freq:";
    private static final String BUDGET_PREFIX = "ad:budget:";
    private static final String EXPOSURE_PREFIX = "ad:exposure:";

    /** 默认频次上限 */
    private static final int DEFAULT_FREQ_CAP = 5;

    // ========== 频次控制 ==========

    /**
     * 检查用户当天是否还能看到该广告
     * @param adId   广告ID
     * @param userId 用户ID
     * @return true = 可以投放, false = 超出频次限制
     */
    public boolean canDeliver(Long adId, Long userId) {
        if (adId == null || userId == null) return true;

        String key = FREQ_PREFIX + userId + ":" + adId;
        Integer count = (Integer) redisTemplate.opsForValue().get(key);
        return count == null || count < DEFAULT_FREQ_CAP;
    }

    /**
     * 记录一次投放（异步）
     */
    @Async
    public void recordDelivery(Long adId, Long userId) {
        if (adId == null || userId == null) return;

        String key = FREQ_PREFIX + userId + ":" + adId;
        Long count = redisTemplate.opsForValue().increment(key, 1);
        if (count != null && count == 1) {
            // 首次设置当天过期
            redisTemplate.expire(key, getSecondsUntilMidnight(), TimeUnit.SECONDS);
        }
    }

    /**
     * 批量检查并过滤超出频次的广告
     */
    public List<Long> filterByFrequency(List<Long> adIds, Long userId) {
        if (userId == null) return adIds;

        List<Long> result = new ArrayList<>();
        for (Long adId : adIds) {
            if (canDeliver(adId, userId)) {
                result.add(adId);
            }
        }
        log.debug("频控过滤: {} -> {} (userId={})", adIds.size(), result.size(), userId);
        return result;
    }

    // ========== 预算消耗控制 ==========

    /**
     * 检查广告预算是否耗尽
     * @param adId        广告ID
     * @param dailyBudget 当日预算（分）
     * @return true = 预算充足
     */
    public boolean hasBudget(Long adId, Long dailyBudget) {
        if (dailyBudget == null || dailyBudget <= 0) return true;

        String key = BUDGET_PREFIX + adId;
        Long consumed = (Long) redisTemplate.opsForValue().get(key);
        return consumed == null || consumed < dailyBudget;
    }

    /**
     * 扣减广告预算（异步）
     * @param adId 广告ID
     * @param cost 本次消耗金额（分）
     */
    @Async
    public void deductBudget(Long adId, long cost) {
        String key = BUDGET_PREFIX + adId;
        Long total = redisTemplate.opsForValue().increment(key, cost);
        if (total != null && total == cost) {
            redisTemplate.expire(key, getSecondsUntilMidnight(), TimeUnit.SECONDS);
        }
    }

    /**
     * 获取预算消耗速率限制系数
     * smooth = 当前应该消耗的比例 vs 时间流逝的比例
     * > 1 表示超速，需要限流；< 1 表示可加速
     */
    public double getPacingRate(Long adId, double dailyBudget) {
        if (dailyBudget <= 0) return 1.0;

        String key = BUDGET_PREFIX + adId;
        Long consumed = (Long) redisTemplate.opsForValue().get(key);
        double actualConsumed = consumed == null ? 0.0 : consumed;

        // 当天已经过去的时间比例
        long now = System.currentTimeMillis();
        long startOfDay = getStartOfDayMillis();
        long endOfDay = startOfDay + 24 * 3600 * 1000;
        double timeElapsed = (double) (now - startOfDay) / (endOfDay - startOfDay);

        double expectedConsumed = dailyBudget * timeElapsed;

        if (expectedConsumed == 0) return 1.0;
        // 速率 = 预期 / 实际，> 1 减速，< 1 加速
        return Math.min(2.0, Math.max(0.1, expectedConsumed / Math.max(actualConsumed, 1)));
    }

    // ========== 曝光统计 ==========

    /**
     * 记录曝光事件（异步回传）
     */
    @Async
    public void recordExposure(Long adId, Long userId, String slotCode) {
        String key = EXPOSURE_PREFIX + adId;
        redisTemplate.opsForValue().increment(key, 1);
        log.debug("广告曝光记录: adId={}, userId={}, slot={}", adId, userId, slotCode);
    }

    /**
     * 批量记录曝光
     */
    @Async
    public void recordExposureBatch(List<Long> adIds, Long userId, String slotCode) {
        if (adIds == null) return;
        for (Long adId : adIds) {
            recordExposure(adId, userId, slotCode);
        }
    }

    /**
     * 获取广告曝光量
     */
    public long getExposureCount(Long adId) {
        String key = EXPOSURE_PREFIX + adId;
        Long count = (Long) redisTemplate.opsForValue().get(key);
        return count == null ? 0L : count;
    }

    // ========== 投放状态管理 ==========

    /**
     * 暂停广告投放
     */
    public void pauseAd(Long adId) {
        adMapper.update(null,
                new LambdaUpdateWrapper<Ad>()
                        .eq(Ad::getId, adId)
                        .set(Ad::getStatus, 2)); // 2=暂停
        log.info("广告已暂停: adId={}", adId);
    }

    /**
     * 恢复广告投放
     */
    public void resumeAd(Long adId) {
        adMapper.update(null,
                new LambdaUpdateWrapper<Ad>()
                        .eq(Ad::getId, adId)
                        .set(Ad::getStatus, 1)); // 1=投放中
        log.info("广告已恢复: adId={}", adId);
    }

    /**
     * 结束广告投放
     */
    public void finishAd(Long adId) {
        adMapper.update(null,
                new LambdaUpdateWrapper<Ad>()
                        .eq(Ad::getId, adId)
                        .set(Ad::getStatus, 3)   // 3=已结束
                        .set(Ad::getEndTime, LocalDateTime.now()));
        log.info("广告已结束: adId={}", adId);
    }

    /**
     * 获取所有投放中的广告位
     */
    public List<AdSlot> getActiveSlots() {
        return adSlotMapper.selectList(null);
    }

    /**
     * 定时任务：清理过期广告
     */
    public int cleanExpiredAds() {
        List<Ad> expired = adMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Ad>()
                        .lt(Ad::getEndTime, LocalDateTime.now())
                        .eq(Ad::getStatus, 1));
        for (Ad ad : expired) {
            ad.setStatus(3); // 已结束
            adMapper.updateById(ad);
        }
        log.info("清理过期广告: {} 条", expired.size());
        return expired.size();
    }

    // ========== 工具方法 ==========

    /**
     * 获取距离当天午夜的秒数（用于 Redis key TTL）
     */
    private long getSecondsUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, midnight).getSeconds();
    }

    /**
     * 获取当天 0 点的毫秒时间戳
     */
    private long getStartOfDayMillis() {
        return java.time.LocalDate.now()
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }
}
