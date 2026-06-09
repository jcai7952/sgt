package com.sgt.order.controller;

import com.sgt.common.entity.User;
import com.sgt.common.mapper.UserMapper;
import com.sgt.common.vo.Result;
import com.sgt.common.entity.Cart;
import com.sgt.common.mapper.CartMapper;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 购物车
 */
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    /** 获取购物车列表 */
    @GetMapping("/list")
    public Result<List<CartVO>> list(@RequestHeader("Authorization") String auth) {
        Long userId = getUserId(auth);
        List<Cart> carts = cartMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .orderByDesc(Cart::getCreateTime));
        List<CartVO> vos = carts.stream().map(c -> {
            CartVO vo = new CartVO();
            vo.id = c.getId();
            vo.productId = c.getProductId();
            vo.quantity = c.getQuantity();
            vo.checked = c.getChecked() == 1;
            Product p = productMapper.selectById(c.getProductId());
            if (p != null) {
                vo.productName = p.getName();
                vo.price = p.getPrice();
                vo.imageUrl = p.getImageUrl();
                vo.stock = p.getStock();
            }
            return vo;
        }).toList();
        return Result.ok(vos);
    }

    /** 添加到购物车 */
    @PostMapping("/add")
    public Result<String> add(@RequestBody CartReq req,
                              @RequestHeader("Authorization") String auth) {
        Long userId = getUserId(auth);
        Cart exist = cartMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Cart>()
                        .eq(Cart::getUserId, userId)
                        .eq(Cart::getProductId, req.productId));
        if (exist != null) {
            exist.setQuantity(exist.getQuantity() + req.quantity);
            cartMapper.updateById(exist);
        } else {
            Cart c = new Cart();
            c.setUserId(userId);
            c.setProductId(req.productId);
            c.setQuantity(req.quantity);
            c.setChecked(1);
            cartMapper.insert(c);
        }
        return Result.ok("ok");
    }

    /** 更新数量 */
    @PutMapping("/update")
    public Result<String> update(@RequestBody CartReq req,
                                 @RequestHeader("Authorization") String auth) {
        Long userId = getUserId(auth);
        Cart c = cartMapper.selectById(req.id);
        if (c == null || !c.getUserId().equals(userId)) return Result.error("无权限");
        c.setQuantity(req.quantity);
        cartMapper.updateById(c);
        return Result.ok("ok");
    }

    /** 删除 */
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id,
                                 @RequestHeader("Authorization") String auth) {
        Long userId = getUserId(auth);
        Cart c = cartMapper.selectById(id);
        if (c == null || !c.getUserId().equals(userId)) return Result.error("无权限");
        cartMapper.deleteById(id);
        return Result.ok("ok");
    }

    private Long getUserId(String auth) {
        // 简化：从 token 解析，实际应由 user-service 提供 SDK
        return 1L; // TODO: 接入 JWT 解析
    }

    // ========== DTO ==========
    public static class CartReq {
        public Long id;
        public Long productId;
        public Integer quantity;
    }

    public static class CartVO {
        public Long id;
        public Long productId;
        public String productName;
        public java.math.BigDecimal price;
        public String imageUrl;
        public Integer quantity;
        public Boolean checked;
        public Integer stock;
    }
}
