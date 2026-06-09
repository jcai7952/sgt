package com.sgt.ad.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Arrays;

/**
 * CTR 预估特征向量
 * 用于逻辑回归模型的特征工程
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdFeature {

    // === 用户特征 (user features) ===
    /** 用户年龄 */
    private double userAge;
    /** 用户性别: 0-未知 1-男 2-女 */
    private double userGender;
    /** 用户历史 CTR */
    private double userHistCtr;
    /** 用户近 7 天活跃天数 */
    private double userActiveDays;
    /** 用户偏好类目是否与广告类目一致: 0/1 */
    private double userCategoryMatch;

    // === 广告特征 (ad features) ===
    /** 广告出价（归一化后） */
    private double adBid;
    /** 广告历史 CTR */
    private double adHistCtr;
    /** 广告曝光量（对数归一化） */
    private double adExposure;
    /** 广告素材类型: 0-图片 1-视频 2-文字 */
    private double adCreativeType;
    /** 广告是否新品: 0/1 */
    private double adIsNew;

    // === 上下文特征 (context features) ===
    /** 时段: 0-上午 1-下午 2-晚上 */
    private double hourSegment;
    /** 是否周末: 0/1 */
    private double isWeekend;
    /** 页面类型: 0-首页 1-搜索页 2-详情页 */
    private double pageType;

    /**
     * 转换为特征数组（LR 模型输入格式）
     * [bias=1.0, userAge, userGender, ..., adIsNew, hourSegment, isWeekend, pageType]
     */
    public double[] toFeatureArray() {
        return new double[]{
                1.0,                // bias
                userAge,
                userGender,
                userHistCtr,
                userActiveDays,
                userCategoryMatch,
                adBid,
                adHistCtr,
                adExposure,
                adCreativeType,
                adIsNew,
                hourSegment,
                isWeekend,
                pageType
        };
    }

    public int dimension() {
        return toFeatureArray().length;
    }
}
