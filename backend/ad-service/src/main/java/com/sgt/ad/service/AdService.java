package com.sgt.ad.service;

import com.sgt.ad.model.AdFeature;
import com.sgt.ad.vo.AdDisplayResult;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.AdSlot;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.AdSlotMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 广告服务 - 检索 + 排序 + 竞价
 * 
 * 核心流程:
 * 1. 根据广告位检索候选广告
 * 2. CTR 预估
 * 3. eCPM = bid * pCTR * 1000
 * 4. 按 eCPM 降序排列，取 topN
 * 
 * 面试亮点：完整广告链路，LR + eCPM 竞价
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdService {

    private final AdMapper adMapper;
    private final AdSlotMapper adSlotMapper;
    private final CtrPredictService ctrPredictService;

    /**
     * 获取指定广告位的展示广告
     * @param slotCode 广告位编码 (home_banner / search_list / detail_bottom)
     * @param userId 用户 ID
     * @return 排序后的广告列表
     */
    public List<AdDisplayResult> getAds(String slotCode, Long userId) {
        // 1. 查找广告位配置
        AdSlot slot = adSlotMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AdSlot>()
                        .eq(AdSlot::getSlotCode, slotCode));
        if (slot == null) {
            log.warn("广告位不存在: {}", slotCode);
            return Collections.emptyList();
        }

        // 2. 检索候选广告（投放中 + 时间段内）
        List<Ad> candidates = adMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Ad>()
                        .eq(Ad::getStatus, 1)
                        .le(Ad::getStartTime, LocalDateTime.now())
                        .ge(Ad::getEndTime, LocalDateTime.now()));

        if (candidates.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 构建特征 + CTR 预估
        Map<Long, AdFeature> features = buildFeatures(candidates, userId, slotCode);
        Map<Long, Double> ctrMap = ctrPredictService.predictCtrBatch(features);

        // 4. 计算 eCPM + 排序
        List<AdDisplayResult> ranked = candidates.stream()
                .map(ad -> {
                    double pCtr = ctrMap.getOrDefault(ad.getId(), 0.001);
                    double ecpm = ad.getBid().doubleValue() * pCtr * 1000;

                    return AdDisplayResult.builder()
                            .adId(ad.getId())
                            .productId(ad.getProductId())
                            .slotCode(slotCode)
                            .bid(ad.getBid())
                            .pCtr(new BigDecimal(pCtr).setScale(6, RoundingMode.HALF_UP))
                            .eCPM(new BigDecimal(ecpm).setScale(4, RoundingMode.HALF_UP))
                            .build();
                })
                .sorted((a, b) -> b.getECPM().compareTo(a.getECPM()))
                .collect(Collectors.toList());

        // 5. 取 topN
        int topN = slot.getMaxCount() != null ? slot.getMaxCount() : 3;
        return ranked.subList(0, Math.min(topN, ranked.size()));
    }

    /**
     * 获取所有有效广告位
     */
    public List<AdSlot> getSlots() {
        return adSlotMapper.selectList(null);
    }

    // ========== 私有方法 ==========

    /**
     * 构建特征向量
     * 模拟从用户画像/Redis 获取真实特征
     */
    private Map<Long, AdFeature> buildFeatures(List<Ad> ads, Long userId, String slotCode) {
        Map<Long, AdFeature> result = new LinkedHashMap<>();
        Random rng = new Random(userId != null ? userId : 1);

        for (Ad ad : ads) {
            AdFeature feature = AdFeature.builder()
                    .userAge(20 + rng.nextDouble() * 30)
                    .userGender(rng.nextInt(3))
                    .userHistCtr(rng.nextDouble() * 0.1)
                    .userActiveDays(rng.nextInt(7) + 1)
                    .userCategoryMatch(rng.nextDouble() > 0.5 ? 1.0 : 0.0)
                    .adBid(ad.getBid().doubleValue() / 100.0)
                    .adHistCtr(rng.nextDouble() * 0.05)
                    .adExposure(Math.log(1 + rng.nextInt(10000)))
                    .adCreativeType(rng.nextInt(3))
                    .adIsNew(rng.nextDouble() > 0.7 ? 1.0 : 0.0)
                    .hourSegment(getHourSegment())
                    .isWeekend(isWeekend() ? 1.0 : 0.0)
                    .pageType(getPageType(slotCode))
                    .build();
            result.put(ad.getId(), feature);
        }
        return result;
    }

    private double getHourSegment() {
        int hour = LocalDateTime.now().getHour();
        if (hour < 12) return 0;
        if (hour < 18) return 1;
        return 2;
    }

    private boolean isWeekend() {
        int day = LocalDateTime.now().getDayOfWeek().getValue();
        return day == 6 || day == 7;
    }

    private double getPageType(String slotCode) {
        if (slotCode == null) return 0;
        if (slotCode.contains("banner") || slotCode.contains("home")) return 0;
        if (slotCode.contains("search")) return 1;
        return 2;
    }
}
