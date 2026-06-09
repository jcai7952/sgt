package com.sgt.search.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductDocument {
    /** ES 文档 ID，与 MySQL 主键一致 */
    private String id;

    /** 商品名称（ik_smart 分词 + keyword 子字段） */
    private String name;

    /** 商品描述（ik_smart 分词） */
    private String description;

    /** 商品类目（keyword 精确匹配） */
    private String category;

    /** 品牌（keyword） */
    private String brand;

    /** 售价 */
    private BigDecimal price;

    /** 库存 */
    private Integer stock;

    /** 销量 */
    private Integer sales;

    /** 评分 (0.0~5.0) */
    private Double rating;

    /** 主图 URL */
    private String imageUrl;

    /** 标签（逗号分隔），如 "新品,热卖,限时" */
    private String tags;
}
