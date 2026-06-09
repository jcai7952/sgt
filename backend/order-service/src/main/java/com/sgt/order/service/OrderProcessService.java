package com.sgt.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Order;
import com.sgt.common.entity.OrderItem;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.OrderItemMapper;
import com.sgt.common.mapper.OrderMapper;
import com.sgt.common.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单处理服务
 *
 * 订单生命周期管理：
 * 1. 下单（校验库存 → 锁库存 → 生成订单）
 * 2. 支付回调处理
 * 3. 发货处理
 * 4. 超时未支付自动取消
 * 5. 退款/售后流程
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderProcessService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;

    /** 订单超时自动取消（分钟） */
    private static final int ORDER_TIMEOUT_MINUTES = 30;

    /**
     * 下单：校验库存 → 扣库存 → 创建订单和订单明细
     */
    @Transactional
    public Order placeOrder(Long userId, List<Map<String, Object>> items, String address) {
        // 1. 校验库存
        for (Map<String, Object> item : items) {
            Long productId = Long.valueOf(item.get("productId").toString());
            int quantity = Integer.parseInt(item.get("quantity").toString());
            Product p = productMapper.selectById(productId);
            if (p == null) throw new RuntimeException("商品不存在: " + productId);
            if (p.getStock() < quantity)
                throw new RuntimeException("库存不足: " + p.getName());
        }

        // 2. 创建订单
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(
                java.math.BigDecimal.valueOf(items.stream()
                        .mapToDouble(item -> {
                            Product p = productMapper.selectById(
                                    Long.valueOf(item.get("productId").toString()));
                            return p.getPrice().doubleValue()
                                    * Integer.parseInt(item.get("quantity").toString());
                        }).sum()));
        order.setAddress(address);
        order.setStatus(0);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(order);

        // 3. 创建订单明细 + 扣库存
        for (Map<String, Object> item : items) {
            Long productId = Long.valueOf(item.get("productId").toString());
            int quantity = Integer.parseInt(item.get("quantity").toString());
            Product p = productMapper.selectById(productId);

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(productId);
            orderItem.setProductName(p.getName());
            orderItem.setPrice(p.getPrice());
            orderItem.setQuantity(quantity);
            orderItem.setCreateTime(LocalDateTime.now());
            orderItemMapper.insert(orderItem);

            // 扣减库存
            p.setStock(p.getStock() - quantity);
            productMapper.updateById(p);
        }

        log.info("订单已创建: orderNo={}, items={}, amount={}",
                order.getOrderNo(), items.size(), order.getTotalAmount());
        return order;
    }

    /**
     * 支付成功回调
     */
    @Transactional
    public void onPaymentSuccess(String orderNo, String payType) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 0) throw new RuntimeException("订单状态异常");

        order.setStatus(1); // 已支付
        order.setPayType(payType);
        order.setPayTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("支付成功: orderNo={}, payType={}", orderNo, payType);
    }

    /**
     * 发货处理
     */
    @Transactional
    public void shipOrder(Long orderId, String trackingNo) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 1) throw new RuntimeException("订单未支付，无法发货");

        order.setStatus(2); // 已发货
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单已发货: orderNo={}, trackingNo={}", order.getOrderNo(), trackingNo);
    }

    /**
     * 确认收货
     */
    @Transactional
    public void confirmReceipt(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 2) throw new RuntimeException("订单未发货");

        order.setStatus(3); // 已完成
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单已完成: orderNo={}", order.getOrderNo());
    }

    /**
     * 取消订单（超时或用户主动取消）
     */
    @Transactional
    public void cancelOrder(Long orderId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 0 && order.getStatus() != 1)
            throw new RuntimeException("当前状态不可取消");

        // 恢复库存
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        for (OrderItem item : items) {
            Product p = productMapper.selectById(item.getProductId());
            if (p != null) {
                p.setStock(p.getStock() + item.getQuantity());
                productMapper.updateById(p);
            }
        }

        order.setStatus(4); // 已取消
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        log.info("订单已取消: orderNo={}, reason={}", order.getOrderNo(), reason);
    }

    /**
     * 定时任务：超时未支付自动取消
     */
    public int cancelTimeoutOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(ORDER_TIMEOUT_MINUTES);
        List<Order> timeoutOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStatus, 0)
                        .lt(Order::getCreateTime, deadline));

        for (Order order : timeoutOrders) {
            cancelOrder(order.getId(), "超时未支付自动取消");
        }

        log.info("超时订单自动取消: {} 单", timeoutOrders.size());
        return timeoutOrders.size();
    }

    /**
     * 获取订单详情（含订单明细）
     */
    public Map<String, Object> getOrderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) return null;

        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));

        Map<String, Object> detail = new java.util.LinkedHashMap<>();
        detail.put("order", order);
        detail.put("items", items);
        detail.put("statusText", statusText(order.getStatus()));

        return detail;
    }

    private String generateOrderNo() {
        return "SGT" + System.currentTimeMillis() + (int) (Math.random() * 1000);
    }

    private String statusText(int status) {
        return switch (status) {
            case 0 -> "待支付";
            case 1 -> "已支付";
            case 2 -> "已发货";
            case 3 -> "已完成";
            case 4 -> "已取消";
            default -> "未知";
        };
    }
}
