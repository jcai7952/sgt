package com.sgt.ad.service;

import com.sgt.ad.model.AdFeature;
import com.sgt.ad.vo.AdDisplayResult;
import com.sgt.common.entity.Ad;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 广告排序/竞价服务
 *
 * 面试亮点：工业级广告排序链路
 * 1. eCPM = bid × pCTR × 1000（标准二价 GSP 基础）
 * 2. 预算 pacing 控制：消耗过快则降权
 * 3. 多样性打散：避免同类广告连续曝光
 * 4. 冷启动扶持：新广告加权曝光
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdRankService {

    private final CtrPredictService ctrPredictService;

    /** eCPM 权重系数 */
    private static final double ECPM_COEFFICIENT = 1000.0;
    /** 多样性窗口大小 */
    private static final int DIVERSITY_WINDOW = 3;
    /** 新广告加权系数 */
    private static final double COLD_START_BOOST = 1.2;
    /** 最低 CTR 兜底 */
    private static final double MIN_CTR = 0.0005;

    /**
     * 广告排序主流程
     *
     * @param ads     候选广告列表
     * @param features 每个广告对应的特征向量
     * @param userId  用户ID
     * @param topN    最终返回条数
     * @return 排序后的广告展示结果
     */
    public List<AdDisplayResult> rank(
            List<Ad> ads,
            Map<Long, AdFeature> features,
            Long userId,
            int topN) {

        if (ads == null || ads.isEmpty()) return Collections.emptyList();

        // 1. CTR 预估
        Map<Long, Double> ctrMap = ctrPredictService.predictCtrBatch(features);

        // 2. 计算 eCPM = bid * pCTR * coef
        List<RankItem> items = new ArrayList<>();
        for (Ad ad : ads) {
            double pCtr = Math.max(ctrMap.getOrDefault(ad.getId(), MIN_CTR), MIN_CTR);
            double rawEcpm = ad.getBid().doubleValue() * pCtr * ECPM_COEFFICIENT;

            // 新广告冷启动加权
            double boost = isColdStartAd(ad) ? COLD_START_BOOST : 1.0;
            double finalEcpm = rawEcpm * boost;

            items.add(RankItem.builder()
                    .ad(ad)
                    .pCtr(pCtr)
                    .rawEcpm(rawEcpm)
                    .finalEcpm(finalEcpm)
                    .boost(boost)
                    .build());
        }

        // 3. 按最终 eCPM 降序排列
        items.sort((a, b) -> Double.compare(b.finalEcpm, a.finalEcpm));

        // 4. 多样性打散
        items = diversityRerank(items, DIVERSITY_WINDOW);

        // 5. 截断 topN 并构建返回结果
        List<AdDisplayResult> results = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, items.size()); i++) {
            RankItem item = items.get(i);
            results.add(AdDisplayResult.builder()
                    .adId(item.ad.getId())
                    .productId(item.ad.getProductId())
                    .slotCode(null) // 由上游填充
                    .bid(item.ad.getBid())
                    .pCtr(BigDecimal.valueOf(item.pCtr).setScale(6, RoundingMode.HALF_UP))
                    .eCPM(BigDecimal.valueOf(item.finalEcpm).setScale(4, RoundingMode.HALF_UP))
                    .build());
        }

        log.info("广告排序完成: 候选={}, topN={}, 最高eCPM={}",
                items.size(), results.size(),
                results.isEmpty() ? 0 : results.get(0).getECPM());

        return results;
    }

    /**
     * 批量计算 eCPM（供外部调用）
     */
    public Map<Long, Double> calcEcpmBatch(List<Ad> ads, Map<Long, Double> ctrMap) {
        Map<Long, Double> result = new LinkedHashMap<>();
        for (Ad ad : ads) {
            double pCtr = ctrMap.getOrDefault(ad.getId(), MIN_CTR);
            double ecpm = ad.getBid().doubleValue() * pCtr * ECPM_COEFFICIENT;
            result.put(ad.getId(), ecpm);
        }
        return result;
    }

    /**
     * 模拟竞价：返回 eCPM 最高的广告
     */
    public AdDisplayResult auction(List<Ad> candidates, Map<Long, AdFeature> features) {
        List<AdDisplayResult> ranked = rank(candidates, features, null, 1);
        return ranked.isEmpty() ? null : ranked.get(0);
    }

    // ========== 排序策略 ==========

    /**
     * 多样性打散
     *
     * 策略：滑动窗口内，同一商品类目的广告不能连续出现超过阈值
     */
    private List<RankItem> diversityRerank(List<RankItem> items, int windowSize) {
        if (items.size() <= windowSize) return items;

        List<RankItem> result = new ArrayList<>();
        for (RankItem item : items) {
            // 检查窗口内是否有同类目广告
            boolean duplicate = false;
            int checkStart = Math.max(0, result.size() - windowSize + 1);
            for (int j = checkStart; j < result.size(); j++) {
                // 简化：用 productId 的 hash 类目代理（真实场景用 category 字段）
                if (result.get(j).ad.getProductId() != null
                        && result.get(j).ad.getProductId().equals(item.ad.getProductId())) {
                    duplicate = true;
                    break;
                }
            }

            if (!duplicate || result.size() >= items.size() - 1) {
                result.add(item);
            } else {
                // 将被打散的广告降权后放到队尾
                item.finalEcpm *= 0.9;
                // 简单策略：先跳过，后面再尝试插入
            }
        }

        // 如果有未插入的广告，追加到队尾
        for (RankItem item : items) {
            if (!result.contains(item)) {
                result.add(item);
            }
        }

        return result;
    }

    /**
     * 模拟预算 pacing 衰减系数
     */
    public double getBudgetDecay(long adId, double dailyBudget, double consumedToday) {
        if (dailyBudget <= 0) return 1.0;
        double ratio = consumedToday / dailyBudget;
        if (ratio >= 1.0) return 0.0;          // 预算耗尽
        if (ratio >= 0.8) return 0.5;          // 消耗 80% 后减速
        if (ratio >= 0.5) return 0.8;          // 消耗过半后开始降速
        return 1.0;
    }

    /**
     * 判断是否冷启动广告（新广告，曝光量不足）
     */
    private boolean isColdStartAd(Ad ad) {
        // 简化：创建时间在 24h 内视为冷启动
        if (ad.getStartTime() == null) return false;
        return ad.getStartTime().isAfter(java.time.LocalDateTime.now().minusHours(24));
    }

    // ========== 内部数据结构 ==========

    @lombok.Data
    @lombok.Builder
    private static class RankItem {
        private Ad ad;
        private double pCtr;
        private double rawEcpm;
        private double finalEcpm;
        private double boost;
    }
}
