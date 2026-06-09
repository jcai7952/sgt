package com.sgt.search.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResult {
    /** 商品 ID */
    private String id;

    /** 商品名称（含高亮 <em>标签） */
    private String name;

    /** 商品描述（含高亮） */
    private String description;

    /** 类目 */
    private String category;

    /** 品牌 */
    private String brand;

    /** 售价 */
    private BigDecimal price;

    /** 销量 */
    private Integer sales;

    /** 评分 */
    private Double rating;

    /** 主图 */
    private String imageUrl;

    /** 标签 */
    private String tags;

    /** ES 评分 */
    private Double score;

    /** 搜索建议（拼写纠错候选词） */
    private String suggestion;

    /** 聚合分析：类目分布 */
    public static class AggregationResult {
        public List<Map<String, Object>> categories;
        public List<Map<String, Object>> brands;
        public long total;
    }
}
