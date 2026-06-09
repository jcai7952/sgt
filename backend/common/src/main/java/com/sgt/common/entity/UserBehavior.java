package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sgt_user_behavior")
public class UserBehavior {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long itemId;
    /** 行为类型: 1-曝光 2-点击 3-收藏 4-加购 5-购买 */
    private Integer behaviorType;
    private String pageType;
    private String sessionId;
    /** JSON: 扩展字段, 如停留时长、滚动深度 */
    private String extra;
    private LocalDateTime timestamp;
}
