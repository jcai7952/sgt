package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sgt_ab_test")
public class ABTest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String description;
    /** 实验场景: search_rank / ad_sort / recommend_algo 等 */
    private String scene;
    /** JSON: 实验组配置 */
    @TableField("`groups`")
    private String groups;
    /** 0-未开始 1-进行中 2-已结束 */
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 流量分配比例 JSON */
    private String trafficSplit;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
