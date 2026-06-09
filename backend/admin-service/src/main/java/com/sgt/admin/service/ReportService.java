package com.sgt.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.UserBehavior;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.UserBehaviorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final UserBehaviorMapper behaviorMapper;
    private final AdMapper adMapper;

    /**
     * 核心指标数据
     */
    public Map<String, Object> getCoreMetrics(String startDate, String endDate) {
        LocalDateTime start = parseStart(startDate);
        LocalDateTime end = parseEnd(endDate);

        // 曝光量
        long exposures = behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, 1)
                        .between(UserBehavior::getTimestamp, start, end));

        // 点击量
        long clicks = behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, 2)
                        .between(UserBehavior::getTimestamp, start, end));

        // 购买量
        long purchases = behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, 5)
                        .between(UserBehavior::getTimestamp, start, end));

        // CTR = 点击 / 曝光
        BigDecimal ctr = exposures > 0
                ? new BigDecimal(clicks).divide(new BigDecimal(exposures), 6, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // 转化率 = 购买 / 点击
        BigDecimal cvr = clicks > 0
                ? new BigDecimal(purchases).divide(new BigDecimal(clicks), 6, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("exposures", exposures);
        metrics.put("clicks", clicks);
        metrics.put("purchases", purchases);
        metrics.put("ctr", ctr.doubleValue());
        metrics.put("cvr", cvr.doubleValue());
        return metrics;
    }

    /**
     * 广告效果报表
     */
    public List<Map<String, Object>> getAdReport(String startDate, String endDate) {
        List<Ad> ads = adMapper.selectList(
                new LambdaQueryWrapper<Ad>()
                        .eq(Ad::getStatus, 1));

        LocalDateTime start = parseStart(startDate);
        LocalDateTime end = parseEnd(endDate);

        return ads.stream().map(ad -> {
            long expos = countBehaviors(ad.getId(), 1, start, end);
            long clicks = countBehaviors(ad.getId(), 2, start, end);
            double ctr = expos > 0 ? (double) clicks / expos : 0;
            double ecpm = ad.getBid().doubleValue() * ctr * 1000;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("adId", ad.getId());
            row.put("productId", ad.getProductId());
            row.put("bid", ad.getBid());
            row.put("exposures", expos);
            row.put("clicks", clicks);
            row.put("ctr", String.format("%.4f", ctr));
            row.put("eCPM", String.format("%.2f", ecpm));
            return row;
        }).collect(Collectors.toList());
    }

    /**
     * 每日趋势
     */
    public List<Map<String, Object>> getDailyTrend(String startDate, String endDate) {
        LocalDate s = LocalDate.parse(startDate);
        LocalDate e = LocalDate.parse(endDate);
        List<Map<String, Object>> trend = new ArrayList<>();

        for (LocalDate d = s; !d.isAfter(e); d = d.plusDays(1)) {
            LocalDateTime dayStart = d.atStartOfDay();
            LocalDateTime dayEnd = d.atTime(LocalTime.MAX);

            long expos = countByType(1, dayStart, dayEnd);
            long clicks = countByType(2, dayStart, dayEnd);

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", d.toString());
            point.put("exposures", expos);
            point.put("clicks", clicks);
            point.put("ctr", expos > 0 ? String.format("%.4f", (double) clicks / expos) : "0");
            trend.add(point);
        }
        return trend;
    }

    private long countByType(int type, LocalDateTime start, LocalDateTime end) {
        return behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, type)
                        .between(UserBehavior::getTimestamp, start, end));
    }

    private long countBehaviors(Long adId, int type, LocalDateTime start, LocalDateTime end) {
        // 简化：adId 通过 extra 字段关联
        return behaviorMapper.selectCount(
                new LambdaQueryWrapper<UserBehavior>()
                        .eq(UserBehavior::getBehaviorType, type)
                        .like(UserBehavior::getExtra, "\"adId\":" + adId)
                        .between(UserBehavior::getTimestamp, start, end));
    }

    private LocalDateTime parseStart(String date) {
        return LocalDate.parse(date != null ? date : "2026-01-01").atStartOfDay();
    }

    private LocalDateTime parseEnd(String date) {
        return (date != null ? LocalDate.parse(date) : LocalDate.now()).atTime(LocalTime.MAX);
    }
}
