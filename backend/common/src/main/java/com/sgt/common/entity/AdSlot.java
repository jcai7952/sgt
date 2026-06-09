package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sgt_ad_slot")
public class AdSlot {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 广告位编码: home_banner / search_list_3 / detail_bottom 等 */
    private String slotCode;
    private String slotName;
    private String pageType;
    private Integer position;
    private Integer maxCount;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
