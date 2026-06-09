package com.sgt.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Cart;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.CartMapper;
import com.sgt.common.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 购物车服务
 *
 * 核心功能：
 * 1. 添加/更新/删除购物车项
 * 2. 购物车列表查询（含商品详情）
 * 3. 合并购物车（登录后合并离线购物车）
 * 4. 勾选/取消勾选
 * 5. 购物车结算
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;

    /**
     * 获取用户购物车列表（含商品详情）
     */
    public List<Map<String, Object>> getCartList(Long userId) {
        List<Cart> carts = cartMapper.selectList(
                new LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .orderByDesc(Cart::getCreateTime));

        return carts.stream().map(c -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("productId", c.getProductId());
            item.put("quantity", c.getQuantity());
            item.put("checked", c.getChecked() == 1);

            Product p = productMapper.selectById(c.getProductId());
            if (p != null) {
                item.put("productName", p.getName());
                item.put("price", p.getPrice());
                item.put("imageUrl", p.getImageUrl());
                item.put("stock", p.getStock());
                item.put("category", p.getCategory());
            }

            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 添加到购物车
     */
    public Cart addToCart(Long userId, Long productId, int quantity) {
        // 验证商品存在
        Product product = productMapper.selectById(productId);
        if (product == null) throw new RuntimeException("商品不存在");
        if (product.getStock() < quantity) throw new RuntimeException("库存不足");

        // 检查是否已存在
        Cart exist = cartMapper.selectOne(
                new LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .eq(Cart::getProductId, productId));

        if (exist != null) {
            exist.setQuantity(exist.getQuantity() + quantity);
            cartMapper.updateById(exist);
            log.info("购物车更新: userId={}, productId={}, qty={}", userId, productId, exist.getQuantity());
            return exist;
        }

        Cart cart = new Cart();
        cart.setUserId(userId);
        cart.setProductId(productId);
        cart.setQuantity(quantity);
        cart.setChecked(1);
        cart.setCreateTime(LocalDateTime.now());
        cartMapper.insert(cart);

        log.info("购物车新增: userId={}, productId={}, qty={}", userId, productId, quantity);
        return cart;
    }

    /**
     * 更新购物车数量
     */
    public void updateQuantity(Long userId, Long cartId, int quantity) {
        Cart cart = validateOwnership(userId, cartId);
        if (quantity <= 0) {
            cartMapper.deleteById(cartId);
            return;
        }
        cart.setQuantity(quantity);
        cartMapper.updateById(cart);
    }

    /**
     * 更新勾选状态
     */
    public void updateChecked(Long userId, Long cartId, boolean checked) {
        Cart cart = validateOwnership(userId, cartId);
        cart.setChecked(checked ? 1 : 0);
        cartMapper.updateById(cart);
    }

    /**
     * 全选/取消全选
     */
    public void selectAll(Long userId, boolean checked) {
        List<Cart> carts = cartMapper.selectList(
                new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
        for (Cart c : carts) {
            c.setChecked(checked ? 1 : 0);
            cartMapper.updateById(c);
        }
    }

    /**
     * 删除购物车项
     */
    public void removeFromCart(Long userId, Long cartId) {
        validateOwnership(userId, cartId);
        cartMapper.deleteById(cartId);
    }

    /**
     * 批量删除
     */
    public void removeBatch(Long userId, List<Long> cartIds) {
        for (Long id : cartIds) {
            validateOwnership(userId, id);
            cartMapper.deleteById(id);
        }
    }

    /**
     * 清空购物车已勾选项
     */
    public void clearChecked(Long userId) {
        List<Cart> checked = cartMapper.selectList(
                new LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .eq(Cart::getChecked, 1));
        for (Cart c : checked) {
            cartMapper.deleteById(c.getId());
        }
        log.info("已清空勾选购物车: userId={}, count={}", userId, checked.size());
    }

    /**
     * 购物车结算预览
     * 返回勾选商品的总价、总数量
     */
    public Map<String, Object> checkoutPreview(Long userId) {
        List<Cart> checked = cartMapper.selectList(
                new LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .eq(Cart::getChecked, 1));

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalCount = 0;
        List<Map<String, Object>> items = new ArrayList<>();

        for (Cart c : checked) {
            Product p = productMapper.selectById(c.getProductId());
            if (p == null) continue;

            BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(c.getQuantity()));
            totalAmount = totalAmount.add(subtotal);
            totalCount += c.getQuantity();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("cartId", c.getId());
            item.put("productId", c.getProductId());
            item.put("productName", p.getName());
            item.put("price", p.getPrice());
            item.put("quantity", c.getQuantity());
            item.put("subtotal", subtotal);
            items.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalAmount", totalAmount);
        result.put("totalCount", totalCount);
        result.put("itemCount", items.size());
        result.put("items", items);

        return result;
    }

    /**
     * 获取购物车数量（顶部角标）
     */
    public long getCartCount(Long userId) {
        return cartMapper.selectCount(
                new LambdaQueryWrapper<Cart>().eq(Cart::getUserId, userId));
    }

    /**
     * 合并购物车：将过期会话的商品合并到登录用户的购物车
     */
    public int mergeCart(Long userId, List<Map<String, Object>> sessionItems) {
        int count = 0;
        for (Map<String, Object> item : sessionItems) {
            try {
                Long productId = Long.valueOf(item.get("productId").toString());
                int quantity = Integer.parseInt(item.getOrDefault("quantity", "1").toString());
                addToCart(userId, productId, quantity);
                count++;
            } catch (Exception e) {
                log.warn("合并购物车失败: {}", item, e);
            }
        }
        log.info("购物车合并: userId={}, merged={}", userId, count);
        return count;
    }

    // ========== 私有方法 ==========

    private Cart validateOwnership(Long userId, Long cartId) {
        Cart cart = cartMapper.selectById(cartId);
        if (cart == null) throw new RuntimeException("购物车项不存在");
        if (!cart.getUserId().equals(userId)) throw new RuntimeException("无权限操作");
        return cart;
    }
}
