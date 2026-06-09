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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 推广计划管理服务
 *
 * 面试亮点：广告投放的策划与优化
 * 1. 推广计划创建与预算分配
 * 2. 投放时段调度
 * 3. 创意素材轮播策略
 * 4. 投放效果对比与优化建议
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignService {

    private final AdMapper adMapper;
    private final AdSlotMapper adSlotMapper;
    private final UserBehaviorMapper behaviorMapper;

    /**
     * 创建推广计划（含预算和投放策略）
     */
    public Ad createCampaign(Ad ad, BigDecimal dailyBudget, int priority) {
        ad.setCreateTime(LocalDateTime.now());
        ad.setStatus(0); // 待审核
        // 扩展字段存储推广计划参数
        ad.setExtra(String.format(
                "{\"dailyBudget\":%s,\"priority\":%d,\"strategy\":\"auto\"}",
                dailyBudget.toString(), priority));
        adMapper.insert(ad);
        log.info("推广计划创建: id={}, budget={}, priority={}", ad.getId(), dailyBudget, priority);
        return ad;
    }

    /**
     * 获取所有推广计划（投放中的广告）
     */
    public List<Map<String, Object>> listCampaigns(Integer status) {
        var wrapper = new LambdaQueryWrapper<Ad>();
        if (status != null) {
            wrapper.eq(Ad::getStatus, status);
        }
        wrapper.orderByDesc(Ad::getCreateTime);

        List<Ad> ads = adMapper.selectList(wrapper);
        return ads.stream().map(this::enrichCampaign).collect(Collectors.toList());
    }

    /**
     * 获取推广计划详情
     */
    public Map<String, Object> getCampaignDetail(Long id) {
        Ad ad = adMapper.selectById(id);
        if (ad == null) throw new RuntimeException("推广计划不存在");

        Map<String, Object> detail = enrichCampaign(ad);

        // 补充效果数据
        detail.put("performance", calculatePerformance(id));
        detail.put("slotAllocation", getAllocation(id));

        return detail;
    }

    /**
     * 预算调整
     */
    public Ad adjustBudget(Long id, BigDecimal newBudget) {
        Ad ad = adMapper.selectById(id);
        if (ad == null) throw new RuntimeException("推广计划不存在");

        ad.setBid(newBudget); // 简化：bid 作为预算
        adMapper.updateById(ad);
        log.info("预算调整: id={}, budget={}", id, newBudget);
        return ad;
    }

    /**
     * 投放策略优化建议
     */
    public List<Map<String, Object>> getOptimizationSuggestions(Long campaignId) {
        List<Map<String, Object>> suggestions = new ArrayList<>();
        Map<String, Object> perf = calculatePerformance(campaignId);

        double ctr = toDouble(perf.get("ctr"));
        double cvr = toDouble(perf.get("cvr"));
        long impressions = toLong(perf.get("impressions"));
        long cost = toLong(perf.get("cost"));

        // 1. CTR 低建议
        if (ctr < 0.01 && impressions > 100) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("type", "CTR_OPTIMIZE");
            s.put("severity", "high");
            s.put("message", "CTR 偏低，建议优化广告素材或调整定向人群");
            s.put("currentCtr", ctr);
            suggestions.add(s);
        }

        // 2. CVR 低建议
        if (cvr < 0.02 && impressions > 100) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("type", "CVR_OPTIMIZE");
            s.put("severity", "medium");
            s.put("message", "转化率偏低，建议优化落地页或调整商品定价");
            s.put("currentCvr", cvr);
            suggestions.add(s);
        }

        // 3. 预算消耗过快
        if (cost > 0 && impressions > 0) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("type", "BUDGET_WARNING");
            s.put("severity", "low");
            s.put("message", "建议关注预算消耗速度，可设置分时投放");
            s.put("estimatedDailyCost", cost);
            suggestions.add(s);
        }

        // 4. 无建议
        if (suggestions.isEmpty()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("type", "OK");
            s.put("severity", "none");
            s.put("message", "当前推广计划表现良好");
            suggestions.add(s);
        }

        return suggestions;
    }

    /**
     * 获取投放时段分布统计
     */
    public Map<Integer, Long> getHourlyDistribution(Long campaignId, LocalDate date) {
        Map<Integer, Long> dist = new LinkedHashMap<>();
        LocalDateTime start = date.atStartOfDay();

        for (int hour = 0; hour < 24; hour++) {
            LocalDateTime hourStart = start.plusHours(hour);
            LocalDateTime hourEnd = hourStart.plusHours(1);

            Long count = behaviorMapper.selectCount(
                    new LambdaQueryWrapper<UserBehavior>()
                            .eq(UserBehavior::getBehaviorType, 2) // 点击
                            .like(UserBehavior::getExtra, "\"adId\":" + campaignId)
                            .ge(UserBehavior::getTimestamp, hourStart)
                            .lt(UserBehavior::getTimestamp, hourEnd));

            dist.put(hour, count != null ? count : 0);
        }

        return dist;
    }

    // ========== 私有方法 ==========

    private Map<String, Object> enrichCampaign(Ad ad) {
        Map<String, Object> campaign = new LinkedHashMap<>();
        campaign.put("id", ad.getId());
        campaign.put("productId", ad.getProductId());
        campaign.put("bid", ad.getBid());
        campaign.put("status", ad.getStatus());
        campaign.put("statusText", getStatusText(ad.getStatus()));
        campaign.put("startTime", ad.getStartTime());
        campaign.put("endTime", ad.getEndTime());
        campaign.put("extra", ad.getExtra());
        return campaign;
    }

    private Map<String, Object> calculatePerformance(Long campaignId) {
        Map<String, Object> perf = new LinkedHashMap<>();
        LocalDateTime start = LocalDateTime.now().minusDays(7).withHour(0);

        for (int type = 1; type <= 5; type++) {
            long count = behaviorMapper.selectCount(
                    new LambdaQueryWrapper<UserBehavior>()
                            .eq(UserBehavior::getBehaviorType, type)
                            .like(UserBehavior::getExtra, "\"adId\":" + campaignId)
                            .ge(UserBehavior::getTimestamp, start));
            perf.put(behaviorName(type), count);
        }

        long exp = (long) perf.getOrDefault("曝光", 0L);
        long click = (long) perf.getOrDefault("点击", 0L);
        long purchase = (long) perf.getOrDefault("购买", 0L);

        perf.put("ctr", exp > 0 ? (double) click / exp : 0);
        perf.put("cvr", click > 0 ? (double) purchase / click : 0);

        Ad ad = adMapper.selectById(campaignId);
        if (ad != null && ad.getBid() != null) {
            perf.put("cost", ad.getBid().multiply(BigDecimal.valueOf(click)));
        }

        return perf;
    }

    private List<Map<String, Object>> getAllocation(Long campaignId) {
        List<Map<String, Object>> slots = new ArrayList<>();
        List<AdSlot> allSlots = adSlotMapper.selectList(null);

        for (AdSlot slot : allSlots) {
            Map<String, Object> alloc = new LinkedHashMap<>();
            alloc.put("slotCode", slot.getSlotCode());
            alloc.put("slotName", slot.getSlotName());
            alloc.put("maxCount", slot.getMaxCount());
            alloc.put("allocated", Math.random() > 0.5); // 模拟分配
            slots.add(alloc);
        }

        return slots;
    }

    private String getStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待审核";
            case 1: return "投放中";
            case 2: return "已暂停";
            case 3: return "已结束";
            case 4: return "审核拒绝";
            default: return "未知";
        }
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

    private double toDouble(Object val) {
        if (val == null) return 0;
        if (val instanceof BigDecimal) return ((BigDecimal) val).doubleValue();
        if (val instanceof Number) return ((Number) val).doubleValue();
        return 0;
    }

    private long toLong(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).longValue();
        return 0;
    }
}
