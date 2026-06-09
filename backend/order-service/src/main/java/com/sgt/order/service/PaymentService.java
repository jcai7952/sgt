package com.sgt.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.Order;
import com.sgt.common.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 支付服务
 *
 * 模拟支付流程：
 * 1. 生成支付单
 * 2. 支付执行（模拟）
 * 3. 支付状态查询
 * 4. 退款处理（模拟）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final OrderMapper orderMapper;

    /** 模拟支付记录 */
    private final Map<String, PaymentRecord> paymentRecords = new ConcurrentHashMap<>();

    /**
     * 创建支付单
     */
    public Map<String, Object> createPayment(String orderNo, String payType) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 0) throw new RuntimeException("订单状态异常");

        String paymentNo = "PAY" + System.currentTimeMillis();

        PaymentRecord record = new PaymentRecord();
        record.setPaymentNo(paymentNo);
        record.setOrderNo(orderNo);
        record.setAmount(order.getTotalAmount());
        record.setPayType(payType);
        record.setStatus("CREATED");
        record.setCreateTime(LocalDateTime.now());

        paymentRecords.put(paymentNo, record);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paymentNo", paymentNo);
        result.put("orderNo", orderNo);
        result.put("amount", order.getTotalAmount());
        result.put("payType", payType);
        result.put("qrCode", "https://mock-qr/pay?no=" + paymentNo); // 模拟二维码

        return result;
    }

    /**
     * 执行支付（模拟）
     */
    public Map<String, Object> executePayment(String paymentNo) {
        PaymentRecord record = paymentRecords.get(paymentNo);
        if (record == null) throw new RuntimeException("支付单不存在");

        record.setStatus("SUCCESS");
        record.setPayTime(LocalDateTime.now());
        paymentRecords.put(paymentNo, record);

        // 更新订单状态
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, record.getOrderNo()));
        if (order != null) {
            order.setStatus(1); // 已支付
            order.setPayType(record.getPayType());
            order.setPayTime(record.getPayTime());
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.updateById(order);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paymentNo", paymentNo);
        result.put("status", "SUCCESS");
        result.put("message", "支付成功");

        log.info("支付执行成功: paymentNo={}, orderNo={}", paymentNo, record.getOrderNo());
        return result;
    }

    /**
     * 查询支付状态
     */
    public Map<String, Object> queryPayment(String paymentNo) {
        PaymentRecord record = paymentRecords.get(paymentNo);
        if (record == null) throw new RuntimeException("支付单不存在");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paymentNo", record.getPaymentNo());
        result.put("orderNo", record.getOrderNo());
        result.put("amount", record.getAmount());
        result.put("payType", record.getPayType());
        result.put("status", record.getStatus());
        result.put("createTime", record.getCreateTime());
        result.put("payTime", record.getPayTime());

        return result;
    }

    /**
     * 退款处理（模拟）
     */
    public Map<String, Object> refund(String orderNo, BigDecimal amount, String reason) {
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
        if (order == null) throw new RuntimeException("订单不存在");
        if (order.getStatus() != 1 && order.getStatus() != 2)
            throw new RuntimeException("当前状态不可退款");

        String refundNo = "REF" + System.currentTimeMillis();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("refundNo", refundNo);
        result.put("orderNo", orderNo);
        result.put("amount", amount);
        result.put("reason", reason);
        result.put("status", "SUCCESS");
        result.put("message", "退款处理中（模拟成功）");

        log.info("退款处理: orderNo={}, amount={}, reason={}", orderNo, amount, reason);
        return result;
    }

    /**
     * 获取支付记录
     */
    public List<PaymentRecord> getPaymentHistory(String orderNo) {
        return paymentRecords.values().stream()
                .filter(r -> r.getOrderNo().equals(orderNo))
                .sorted(Comparator.comparing(PaymentRecord::getCreateTime).reversed())
                .toList();
    }

    /**
     * 获取支付方式列表
     */
    public List<Map<String, Object>> getPaymentMethods() {
        List<Map<String, Object>> methods = new ArrayList<>();

        Map<String, Object> alipay = new LinkedHashMap<>();
        alipay.put("code", "ALIPAY");
        alipay.put("name", "支付宝");
        alipay.put("icon", "/icons/alipay.png");
        methods.add(alipay);

        Map<String, Object> wechat = new LinkedHashMap<>();
        wechat.put("code", "WECHAT");
        wechat.put("name", "微信支付");
        wechat.put("icon", "/icons/wechat.png");
        methods.add(wechat);

        return methods;
    }

    // ========== 内部类 ==========

    @lombok.Data
    public static class PaymentRecord {
        private String paymentNo;
        private String orderNo;
        private BigDecimal amount;
        private String payType;
        private String status;
        private LocalDateTime createTime;
        private LocalDateTime payTime;
    }
}
