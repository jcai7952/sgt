package com.sgt.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 库存管理服务
 *
 * 面试亮点：高并发库存方案
 * 1. Redis 库存缓存（减少 DB 压力）
 * 2. 乐观锁扣库存（防止超卖）
 * 3. 库存预警机制
 * 4. 异步库存同步
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final String STOCK_CACHE_KEY = "stock:product:";
    private static final int STOCK_CACHE_TTL_MIN = 30;
    private static final int STOCK_WARN_THRESHOLD = 10;

    private final ProductMapper productMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 获取商品库存（先查 Redis，再查 DB）
     */
    public int getStock(Long productId) {
        String key = STOCK_CACHE_KEY + productId;

        Integer cached = (Integer) redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return cached;
        }

        Product product = productMapper.selectById(productId);
        if (product == null) return 0;

        int stock = product.getStock() != null ? product.getStock() : 0;
        redisTemplate.opsForValue().set(key, stock, STOCK_CACHE_TTL_MIN, TimeUnit.MINUTES);
        return stock;
    }

    /**
     * 批量查询库存
     */
    public Map<Long, Integer> getStockBatch(List<Long> productIds) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        for (Long id : productIds) {
            result.put(id, getStock(id));
        }
        return result;
    }

    /**
     * 扣减库存（乐观锁 + 事务）
     */
    @Transactional
    public boolean deductStock(Long productId, int quantity) {
        Product product = productMapper.selectById(productId);
        if (product == null) throw new RuntimeException("商品不存在");

        int currentStock = product.getStock() != null ? product.getStock() : 0;
        if (currentStock < quantity) {
            log.warn("库存不足: productId={}, need={}, have={}", productId, quantity, currentStock);
            return false;
        }

        // 乐观锁更新
        boolean success = productMapper.update(null,
                new LambdaUpdateWrapper<Product>()
                        .eq(Product::getId, productId)
                        .ge(Product::getStock, quantity) // 乐观锁条件
                        .setSql("stock = stock - " + quantity)) > 0;

        if (success) {
            // 同步 Redis
            String key = STOCK_CACHE_KEY + productId;
            redisTemplate.opsForValue().set(key, currentStock - quantity, STOCK_CACHE_TTL_MIN, TimeUnit.MINUTES);

            // 低库存预警
            if (currentStock - quantity <= STOCK_WARN_THRESHOLD) {
                log.warn("库存预警: productId={}, stock={}", productId, currentStock - quantity);
            }
        }

        return success;
    }

    /**
     * 恢复库存（订单取消/退款）
     */
    @Transactional
    public void restoreStock(Long productId, int quantity) {
        productMapper.update(null,
                new LambdaUpdateWrapper<Product>()
                        .eq(Product::getId, productId)
                        .setSql("stock = stock + " + quantity));

        // 刷新 Redis 缓存
        String key = STOCK_CACHE_KEY + productId;
        redisTemplate.delete(key);

        log.info("库存已恢复: productId={}, restored={}", productId, quantity);
    }

    /**
     * 批量恢复库存
     */
    @Transactional
    public void restoreStockBatch(Map<Long, Integer> productQuantities) {
        for (Map.Entry<Long, Integer> entry : productQuantities.entrySet()) {
            restoreStock(entry.getKey(), entry.getValue());
        }
    }

    /**
     * 修改库存（管理后台）
     */
    @Transactional
    public void setStock(Long productId, int newStock) {
        Product product = new Product();
        product.setId(productId);
        product.setStock(newStock);
        productMapper.updateById(product);

        // 刷新缓存
        String key = STOCK_CACHE_KEY + productId;
        redisTemplate.opsForValue().set(key, newStock, STOCK_CACHE_TTL_MIN, TimeUnit.MINUTES);

        log.info("库存已修改: productId={}, newStock={}", productId, newStock);
    }

    /**
     * 获取低库存预警商品列表
     */
    public List<Map<String, Object>> getLowStockProducts() {
        List<Product> lowStock = productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .le(Product::getStock, STOCK_WARN_THRESHOLD)
                        .gt(Product::getStock, 0));

        return lowStock.stream().map(p -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.getId());
            item.put("productName", p.getName());
            item.put("stock", p.getStock());
            item.put("warning", "库存低于 " + STOCK_WARN_THRESHOLD);
            return item;
        }).toList();
    }

    /**
     * 获取已售罄商品列表
     */
    public List<Map<String, Object>> getOutOfStockProducts() {
        List<Product> outStock = productMapper.selectList(
                new LambdaQueryWrapper<Product>().eq(Product::getStock, 0));

        return outStock.stream().map(p -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.getId());
            item.put("productName", p.getName());
            item.put("status", "售罄");
            return item;
        }).toList();
    }

    /**
     * 预热库存到缓存
     */
    public int warmUpCache() {
        List<Product> products = productMapper.selectList(null);
        int count = 0;
        for (Product p : products) {
            String key = STOCK_CACHE_KEY + p.getId();
            redisTemplate.opsForValue().set(key,
                    p.getStock() != null ? p.getStock() : 0,
                    STOCK_CACHE_TTL_MIN, TimeUnit.MINUTES);
            count++;
        }
        log.info("库存缓存预热完成: {} 条", count);
        return count;
    }
}
