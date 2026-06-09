package com.sgt.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sgt_user_profile")
public class UserProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    /** JSON: 标签向量, 如 {"category_电子":0.8, "brand_Apple":0.6,...} */
    private String tagVector;
    /** JSON: 偏好类目 TOP5 */
    private String preferCategories;
    /** JSON: 类目偏好权重 */
    private String categoryPreference;
    /** JSON: 品牌偏好权重 */
    private String brandPreference;
    /** 平均消费价格 */
    private Double avgPrice;
    /** 行为总次数 */
    private Integer behaviorCount;
    /** 最近活跃时间 */
    private LocalDateTime lastActiveTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
