package com.sgt.recommend.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RecommendItem {
    private Long productId;
    private String productName;
    private BigDecimal price;
    private String imageUrl;
    private Double score;
    private String reason;  // 推荐理由: "UserCF" / "ItemCF" / "Hybrid" / "热门推荐"
}
