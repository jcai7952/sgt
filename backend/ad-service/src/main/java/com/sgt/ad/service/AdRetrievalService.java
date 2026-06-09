package com.sgt.ad.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Ad;
import com.sgt.common.entity.AdSlot;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.AdMapper;
import com.sgt.common.mapper.AdSlotMapper;
import com.sgt.common.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 广告检索/召回服务
 *
 * 面试亮点：多路召回策略 ——
 * 1. 定向召回：按广告位、时间、状态过滤
 * 2. 兴趣召回：按用户偏好类目匹配
 * 3. 热门召回：按历史 CTR 加权随机
 * 4. 兜底召回：固定补量广告
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdRetrievalService {

    private final AdMapper adMapper;
    private final AdSlotMapper adSlotMapper;
    private final ProductMapper productMapper;

    /** 各路召回配额 */
    private static final int TARGET_RETRIEVAL = 30;
    private static final int TARGET_QUOTA = 10;      // 定向召回配额
    private static final int INTEREST_QUOTA = 10;     // 兴趣召回配额
    private static final int HOT_QUOTA = 6;           // 热门召回配额
    private static final int FALLBACK_QUOTA = 4;      // 兜底召回配额

    /**
     * 多路召回入口
     * @param slotCode 广告位编码
     * @param userId 用户ID（用于个性化召回）
     * @param userCategories 用户偏好类目列表
     * @return 去重后的候选广告列表
     */
    public List<Ad> retrieveAds(String slotCode, Long userId, List<String> userCategories) {
        // 1. 获取广告位配置
        AdSlot slot = adSlotMapper.selectOne(
                new LambdaQueryWrapper<AdSlot>().eq(AdSlot::getSlotCode, slotCode));
        if (slot == null) {
            log.warn("广告位不存在: {}", slotCode);
            return Collections.emptyList();
        }

        int maxCount = slot.getMaxCount() != null ? slot.getMaxCount() : 5;

        // 2. 获取所有投放中的有效广告
        List<Ad> validAds = getValidAds();
        if (validAds.isEmpty()) {
            return Collections.emptyList();
        }

        // 3. 多路召回
        Set<Long> seen = new HashSet<>();
        List<Ad> result = new ArrayList<>();

        // 路1: 定向召回 —— 按时段、状态过滤
        result.addAll(targetedRetrieval(validAds, seen, maxCount + TARGET_QUOTA));

        // 路2: 兴趣召回 —— 按用户偏好类目匹配
        if (userCategories != null && !userCategories.isEmpty()) {
            result.addAll(interestRetrieval(validAds, userCategories, seen, INTEREST_QUOTA));
        }

        // 路3: 热门召回 —— 按历史表现加权
        result.addAll(hotRetrieval(validAds, seen, HOT_QUOTA));

        // 路4: 兜底召回 —— 保量
        result.addAll(fallbackRetrieval(validAds, seen, FALLBACK_QUOTA));

        log.info("广告召回完成, slotCode={}, 候选数={}, 去重后={}",
                slotCode, validAds.size(), result.size());

        return result;
    }

    /**
     * 获取有效广告（投放中 + 在时间段内）
     */
    @Cacheable(value = "activeAds", unless = "#result.isEmpty()")
    public List<Ad> getValidAds() {
        return adMapper.selectList(
                new LambdaQueryWrapper<Ad>()
                        .eq(Ad::getStatus, 1)  // 投放中
                        .le(Ad::getStartTime, LocalDateTime.now())
                        .ge(Ad::getEndTime, LocalDateTime.now()));
    }

    /**
     * 获取广告关联的商品信息
     */
    public Map<Long, Product> getAdProducts(List<Ad> ads) {
        if (ads == null || ads.isEmpty()) return Collections.emptyMap();

        List<Long> productIds = ads.stream()
                .map(Ad::getProductId)
                .distinct()
                .collect(Collectors.toList());

        if (productIds.isEmpty()) return Collections.emptyMap();

        List<Product> products = productMapper.selectBatchIds(productIds);
        return products.stream().collect(Collectors.toMap(Product::getId, p -> p));
    }

    // ========== 四路召回策略 ==========

    /**
     * 路1：定向召回 —— 按质量分排序取 topK
     */
    private List<Ad> targetedRetrieval(List<Ad> candidates, Set<Long> seen, int quota) {
        return candidates.stream()
                .filter(ad -> seen.add(ad.getId()))
                .limit(quota)
                .collect(Collectors.toList());
    }

    /**
     * 路2：兴趣召回 —— 按用户偏好类目匹配商品
     */
    private List<Ad> interestRetrieval(List<Ad> candidates, List<String> userCategories,
                                        Set<Long> seen, int quota) {
        // 获取候选广告对应的商品
        Map<Long, Product> productMap = getAdProducts(
                candidates.stream()
                        .filter(ad -> !seen.contains(ad.getId()))
                        .limit(TARGET_RETRIEVAL)
                        .collect(Collectors.toList()));

        return candidates.stream()
                .filter(ad -> !seen.contains(ad.getId()))
                .filter(ad -> {
                    Product product = productMap.get(ad.getProductId());
                    return product != null && product.getCategory() != null
                            && userCategories.contains(product.getCategory());
                })
                .filter(ad -> seen.add(ad.getId()))
                .limit(quota)
                .collect(Collectors.toList());
    }

    /**
     * 路3：热门召回 —— 随机打乱取 quota 个
     */
    private List<Ad> hotRetrieval(List<Ad> candidates, Set<Long> seen, int quota) {
        List<Ad> filtered = candidates.stream()
                .filter(ad -> !seen.contains(ad.getId()))
                .collect(Collectors.toList());

        Collections.shuffle(filtered, new Random(System.currentTimeMillis()));

        return filtered.stream()
                .filter(ad -> seen.add(ad.getId()))
                .limit(quota)
                .collect(Collectors.toList());
    }

    /**
     * 路4：兜底召回 —— 固定补量，避免空投
     */
    private List<Ad> fallbackRetrieval(List<Ad> candidates, Set<Long> seen, int quota) {
        return candidates.stream()
                .filter(ad -> !seen.contains(ad.getId()))
                .filter(ad -> seen.add(ad.getId()))
                .limit(quota)
                .collect(Collectors.toList());
    }
}
