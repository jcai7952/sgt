package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 搜索日志表 - 持久化搜索分析数据
 * 配合 SearchAnalyticsService，为 Dashboard 提供长期分析
 */
@Data
@TableName("sgt_search_log")
public class SearchLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID（未登录为 0） */
    private Long userId;

    /** 搜索关键词 */
    private String keyword;

    /** 搜索结果数 */
    private Integer resultCount;

    /** 搜索耗时 ms */
    private Long costMs;

    /** 页面来源：home / search / product */
    private String sourcePage;

    /** 是否有点击结果 */
    private Integer hasClick;

    /** 用户 IP（可选） */
    private String clientIp;

    /** 用户设备标识 */
    private String sessionId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
