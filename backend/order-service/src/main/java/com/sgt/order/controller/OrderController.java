package com.sgt.order.controller;

import com.sgt.common.entity.Cart;
import com.sgt.common.entity.Order;
import com.sgt.common.entity.OrderItem;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.CartMapper;
import com.sgt.common.mapper.OrderItemMapper;
import com.sgt.common.mapper.OrderMapper;
import com.sgt.common.mapper.ProductMapper;
import com.sgt.common.vo.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final CartMapper cartMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;

    /**
     * 创建订单（从购物车勾选的商品）
     * POST /api/order/create
     * body: { cartIds: [1,2,3], address: "..." }
     */
    @PostMapping("/create")
    public Result<OrderVO> create(@RequestBody CreateReq req,
                                   @RequestHeader("Authorization") String auth) {
        Long userId = 1L; // TODO: 从 JWT 解析

        List<Cart> carts = cartMapper.selectBatchIds(req.cartIds).stream()
                .filter(c -> c.getUserId().equals(userId) && c.getChecked() == 1)
                .toList();
        if (carts.isEmpty()) return Result.error("购物车为空");

        BigDecimal total = BigDecimal.ZERO;
        for (Cart c : carts) {
            Product p = productMapper.selectById(c.getProductId());
            if (p == null || p.getStock() < c.getQuantity())
                return Result.error("商品库存不足: " + (p != null ? p.getName() : c.getProductId()));
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(c.getQuantity())));
        }

        // 创建订单
        Order order = new Order();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setTotalAmount(total);
        order.setStatus(0); // 待支付
        order.setAddress(req.address);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.insert(order);

        // 创建订单明细 & 扣库存
        for (Cart c : carts) {
            Product p = productMapper.selectById(c.getProductId());
            OrderItem item = new OrderItem();
            item.setOrderId(order.getId());
            item.setProductId(c.getProductId());
            item.setProductName(p.getName());
            item.setPrice(p.getPrice());
            item.setQuantity(c.getQuantity());
            item.setCreateTime(LocalDateTime.now());
            orderItemMapper.insert(item);

            p.setStock(p.getStock() - c.getQuantity());
            productMapper.updateById(p);
        }

        // 清空购物车
        for (Cart c : carts) cartMapper.deleteById(c.getId());

        OrderVO vo = new OrderVO();
        vo.orderNo = order.getOrderNo();
        vo.totalAmount = order.getTotalAmount();
        vo.status = order.getStatus();
        return Result.ok(vo);
    }

    /**
     * 我的订单列表
     */
    @GetMapping("/list")
    public Result<List<Order>> list(@RequestHeader("Authorization") String auth) {
        Long userId = 1L; // TODO: JWT
        List<Order> orders = orderMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Order>()
                        .eq(Order::getUserId, userId)
                        .orderByDesc(Order::getCreateTime));
        return Result.ok(orders);
    }

    /**
     * 模拟支付
     * POST /api/order/pay/{orderNo}
     */
    @PostMapping("/pay/{orderNo}")
    public Result<String> pay(@PathVariable String orderNo) {
        Order order = orderMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo));
        if (order == null) return Result.error("订单不存在");
        if (order.getStatus() != 0) return Result.error("订单状态异常");
        order.setStatus(1); // 已支付
        order.setPayTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return Result.ok("支付成功");
    }

    /**
     * 取消订单
     */
    @PostMapping("/cancel/{orderNo}")
    public Result<String> cancel(@PathVariable String orderNo) {
        Order order = orderMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo));
        if (order == null) return Result.error("订单不存在");
        if (order.getStatus() != 0) return Result.error("只能取消未支付订单");
        order.setStatus(4); // 已取消
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);
        return Result.ok("已取消");
    }

    // ========== 工具 ==========

    private String generateOrderNo() {
        return "SGT" + System.currentTimeMillis() + (int)(Math.random() * 1000);
    }

    // ========== DTO ==========
    public static class CreateReq {
        public List<Long> cartIds;
        public String address;
    }

    public static class OrderVO {
        public String orderNo;
        public BigDecimal totalAmount;
        public Integer status;
    }
}
