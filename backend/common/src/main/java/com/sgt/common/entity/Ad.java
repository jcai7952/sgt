package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sgt_ad")
public class Ad {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long slotId;
    private String title;
    private String imageUrl;
    private String targetUrl;
    private BigDecimal bid;
    @TableField("p_ctr")
    private Double pCtr;
    /** 0-待审核 1-投放中 2-暂停 3-结束 */
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** JSON: 扩展字段（日预算、优先级、投放策略等） */
    private String extra;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
