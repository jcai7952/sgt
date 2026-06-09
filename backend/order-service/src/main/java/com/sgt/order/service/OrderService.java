package com.sgt.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Order;
import com.sgt.common.entity.OrderItem;
import com.sgt.common.mapper.OrderItemMapper;
import com.sgt.common.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单服务
 *
 * 核心功能：
 * 1. 订单 CRUD
 * 2. 订单状态流转（支付→发货→完成→售后）
 * 3. 订单查询（分页、按状态过滤）
 * 4. 订单统计
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    /**
     * 生成订单号
     */
    public String generateOrderNo() {
        return "SGT" + System.currentTimeMillis() + (int) (Math.random() * 1000);
    }

    /**
     * 创建订单
     */
    @Transactional
    public Order createOrder(Long userId, BigDecimal totalAmount, String address) {
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setAddress(address);
        order.setStatus(0); // 待支付
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(order);
        log.info("订单创建: orderNo={}, amount={}", order.getOrderNo(), totalAmount);
        return order;
    }

    /**
     * 获取用户订单列表
     */
    public List<Order> getUserOrders(Long userId, Integer status, int limit) {
        var wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        wrapper.last("LIMIT " + limit);
        return orderMapper.selectList(wrapper);
    }

    /**
     * 分页查询订单
     */
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<Order> pageOrders(
            Long userId, Integer status, int page, int pageSize) {
        var wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getCreateTime);
        if (userId != null) wrapper.eq(Order::getUserId, userId);
        if (status != null) wrapper.eq(Order::getStatus, status);
        return orderMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize),
                wrapper);
    }

    /**
     * 通过订单号查询
     */
    public Order getByOrderNo(String orderNo) {
        return orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
    }

    /**
     * 获取订单明细
     */
    public List<OrderItem> getOrderItems(Long orderId) {
        return orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
    }

    /**
     * 订单状态流转
     */
    @Transactional
    public void updateStatus(Long orderId, int newStatus) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new RuntimeException("订单不存在");

        if (!isValidTransition(order.getStatus(), newStatus)) {
            throw new RuntimeException("订单状态流转不合法: " + order.getStatus() + " -> " + newStatus);
        }

        order.setStatus(newStatus);
        order.setUpdateTime(LocalDateTime.now());

        if (newStatus == 1) order.setPayTime(LocalDateTime.now());

        orderMapper.updateById(order);
        log.info("订单状态变更: orderNo={}, {} -> {}", order.getOrderNo(),
                statusText(order.getStatus()), statusText(newStatus));
    }

    /**
     * 获取订单统计
     */
    public Map<String, Object> getOrderStats(Long userId) {
        Map<String, Object> stats = new LinkedHashMap<>();

        for (int status = 0; status <= 4; status++) {
            Long count = orderMapper.selectCount(
                    new LambdaQueryWrapper<Order>()
                            .eq(Order::getUserId, userId)
                            .eq(Order::getStatus, status));
            stats.put(statusText(status), count != null ? count : 0);
        }

        // 总消费
        List<Order> completed = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, userId)
                        .eq(Order::getStatus, 3)); // 已完成
        BigDecimal totalSpent = completed.stream()
                .map(Order::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalSpent", totalSpent);

        return stats;
    }

    /**
     * 查询指定时间范围内的订单
     */
    public List<Order> getOrdersByTimeRange(LocalDateTime start, LocalDateTime end, Integer status) {
        var wrapper = new LambdaQueryWrapper<Order>()
                .ge(Order::getCreateTime, start)
                .le(Order::getCreateTime, end);
        if (status != null) wrapper.eq(Order::getStatus, status);
        return orderMapper.selectList(wrapper);
    }

    // ========== 工具方法 ==========

    private boolean isValidTransition(int from, int to) {
        // 0-待支付 → 1-已支付/4-已取消
        // 1-已支付 → 2-已发货/4-已取消
        // 2-已发货 → 3-已完成
        return switch (from) {
            case 0 -> to == 1 || to == 4;
            case 1 -> to == 2 || to == 4;
            case 2 -> to == 3;
            default -> false;
        };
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
