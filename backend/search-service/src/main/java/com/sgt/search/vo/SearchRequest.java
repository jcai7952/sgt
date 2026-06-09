package com.sgt.search.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SearchRequest {
    /** 搜索关键词 */
    private String keyword;

    /** 类目过滤 */
    private String category;

    /** 品牌过滤 */
    private String brand;

    /** 最低价格 */
    private BigDecimal priceMin;

    /** 最高价格 */
    private BigDecimal priceMax;

    /** 最低评分 */
    private Double ratingMin;

    /** 排序字段: _score(默认)/price/sales/rating */
    private String sortBy = "_score";

    /** 排序方向: asc/desc */
    private String sortOrder = "desc";

    /** 页码 (从1开始) */
    private Integer page = 1;

    /** 每页数量 */
    private Integer pageSize = 20;
}
