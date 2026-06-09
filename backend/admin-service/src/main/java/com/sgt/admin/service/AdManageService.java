package com.sgt.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.AdSlot;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.AdSlotMapper;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 广告投放管理服务
 *
 * 面试亮点：广告运营后台核心服务
 * 1. 广告 CRUD + 状态流转
 * 2. 广告位管理
 * 3. 出价策略管理
 * 4. 广告效果数据查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdManageService {

    private final AdMapper adMapper;
    private final AdSlotMapper adSlotMapper;
    private final UserBehaviorMapper behaviorMapper;

    // ========== 广告管理 ==========

    public List<Ad> listAds(int page, int pageSize, Integer status) {
        var wrapper = new LambdaQueryWrapper<Ad>()
                .orderByDesc(Ad::getCreateTime);
        if (status != null) {
            wrapper.eq(Ad::getStatus, status);
        }
        var result = adMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize),
                wrapper);
        return result.getRecords();
    }

    public Ad getAd(Long id) {
        return adMapper.selectById(id);
    }

    public Ad createAd(Ad ad) {
        ad.setCreateTime(LocalDateTime.now());
        ad.setStatus(0); // 0-待审核
        adMapper.insert(ad);
        log.info("广告创建成功: id={}, productId={}, bid={}", ad.getId(), ad.getProductId(), ad.getBid());
        return ad;
    }

    public Ad updateAd(Long id, Ad ad) {
        ad.setId(id);
        adMapper.updateById(ad);
        return ad;
    }

    public void deleteAd(Long id) {
        adMapper.deleteById(id);
    }

    /**
     * 广告审核
     */
    public Ad auditAd(Long id, boolean approved) {
        Ad ad = adMapper.selectById(id);
        if (ad == null) throw new RuntimeException("广告不存在");

        ad.setStatus(approved ? 1 : 4); // 1-投放中, 4-审核拒绝
        adMapper.updateById(ad);
        log.info("广告审核: id={}, approved={}", id, approved);
        return ad;
    }

    /**
     * 批量操作广告状态
     */
    public int batchUpdateStatus(List<Long> ids, Integer status) {
        int count = 0;
        for (Long id : ids) {
            Ad ad = new Ad();
            ad.setId(id);
            ad.setStatus(status);
            adMapper.updateById(ad);
            count++;
        }
        log.info("批量更新广告状态: {} -> status={}", count, status);
        return count;
    }

    // ========== 广告位管理 ==========

    public List<AdSlot> listSlots() {
        return adSlotMapper.selectList(null);
    }

    public AdSlot createSlot(AdSlot slot) {
        adSlotMapper.insert(slot);
        return slot;
    }

    public AdSlot updateSlot(Long id, AdSlot slot) {
        slot.setId(id);
        adSlotMapper.updateById(slot);
        return slot;
    }

    public void deleteSlot(Long id) {
        adSlotMapper.deleteById(id);
    }

    // ========== 广告效果数据 ==========

    /**
     * 获取单个广告的详细效果数据
     */
    public Map<String, Object> getAdPerformance(Long adId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("adId", adId);

        // 各行为类型统计
        for (int type = 1; type <= 5; type++) {
            long count = countAdBehaviors(adId, type, start, end);
            data.put(behaviorName(type), count);
        }

        // 计算转化率
        long exp = (long) data.getOrDefault("曝光", 0L);
        long click = (long) data.getOrDefault("点击", 0L);
        long purchase = (long) data.getOrDefault("购买", 0L);

        double ctr = exp > 0 ? (double) click / exp : 0;
        double cvr = click > 0 ? (double) purchase / click : 0;

        data.put("ctr", BigDecimal.valueOf(ctr).setScale(6, RoundingMode.HALF_UP));
        data.put("cvr", BigDecimal.valueOf(cvr).setScale(6, RoundingMode.HALF_UP));

        // eCPM
        Ad ad = adMapper.selectById(adId);
        if (ad != null && ad.getBid() != null) {
            data.put("eCPM", BigDecimal.valueOf(ad.getBid().doubleValue() * ctr * 1000)
                    .setScale(4, RoundingMode.HALF_UP));
        }

        return data;
    }

    /**
     * 广告消耗统计
     */
    public Map<String, Object> getAdCost(Long adId, LocalDate date) {
        Map<String, Object> cost = new LinkedHashMap<>();
        cost.put("adId", adId);
        cost.put("date", date.toString());

        // 模拟消耗
        long clicks = countAdBehaviors(adId, 2, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        Ad ad = adMapper.selectById(adId);

        if (ad != null && ad.getBid() != null) {
            cost.put("estimatedCost", ad.getBid().multiply(BigDecimal.valueOf(clicks)));
            cost.put("clicks", clicks);
        }

        return cost;
    }

    /**
     * 获取所有投放中广告的汇总统计
     */
    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();

        long total = adMapper.selectCount(null);
        long active = adMapper.selectCount(
                new LambdaQueryWrapper<Ad>().eq(Ad::getStatus, 1));
        long pending = adMapper.selectCount(
                new LambdaQueryWrapper<Ad>().eq(Ad::getStatus, 0));

        summary.put("totalAds", total);
        summary.put("activeAds", active);
        summary.put("pendingAds", pending);
        summary.put("totalSlots", adSlotMapper.selectCount(null));

        return summary;
    }

    // ========== 工具方法 ==========

    private long countAdBehaviors(Long adId, int type, LocalDateTime start, LocalDateTime end) {
        return behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, type)
                        .like(UserBehavior::getExtra, "\"adId\":" + adId)
                        .between(UserBehavior::getTimestamp, start, end));
    }

    private String behaviorName(int type) {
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
