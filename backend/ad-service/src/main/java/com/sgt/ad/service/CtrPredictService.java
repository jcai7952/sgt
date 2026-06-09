package com.sgt.ad.service;

import com.sgt.ad.model.AdFeature;
import com.sgt.ad.model.LogisticRegression;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * CTR 预估服务
 * 
 * 面试亮点：离线训练 + 在线推理分离
 * - 离线: 用历史行为日志训练 LR
 * - 在线: 实时特征工程 + 模型推理
 */
@Slf4j
@Service
public class CtrPredictService {

    private LogisticRegression model;

    /** 特征维度 = bias(1) + 13 个特征（见 AdFeature） */
    private static final int FEATURE_DIM = 14;

    @PostConstruct
    public void init() {
        // 初始化模型
        this.model = new LogisticRegression(FEATURE_DIM, 0.01, 0.001);

        // 用模拟训练数据 warm-up
        List<double[]> featuresList = new ArrayList<>();
        List<Double> labelsList = new ArrayList<>();
        Random rng = new Random(42);

        for (int i = 0; i < 500; i++) {
            double[] feats = generateMockFeature(rng);
            double label = generateMockLabel(feats, rng);
            featuresList.add(feats);
            labelsList.add(label);
        }

        double[][] feats = featuresList.toArray(new double[0][]);
        double[] labels = labelsList.stream().mapToDouble(Double::doubleValue).toArray();

        model.trainBatch(feats, labels, 50);
        log.info("CTR 预估模型初始化完成");
    }

    /**
     * 预估单个广告的 CTR
     */
    public double predictCtr(AdFeature feature) {
        return model.predict(feature.toFeatureArray());
    }

    /**
     * 批量预估 CTR
     */
    public Map<Long, Double> predictCtrBatch(Map<Long, AdFeature> adFeatures) {
        Map<Long, Double> result = new LinkedHashMap<>();
        for (Map.Entry<Long, AdFeature> entry : adFeatures.entrySet()) {
            result.put(entry.getKey(), predictCtr(entry.getValue()));
        }
        return result;
    }

    // ========== 模拟训练数据 ==========

    private double[] generateMockFeature(Random rng) {
        double[] f = new double[FEATURE_DIM];
        // 默认先构造 13 个原始特征，toFeatureArray() 会自动在最前面加 bias=1.0
        // 这里把特征放入 1~13 位置(跳过 bias)
        for (int i = 1; i < FEATURE_DIM; i++) {
            f[i] = rng.nextDouble();
        }
        // 部分特征相关性增强
        f[1] = rng.nextDouble() * 0.6 + (rng.nextBoolean() ? 0.3 : 0.0);  // gender
        f[5] = rng.nextDouble() * 0.5 + 0.2;  // ad hist ctr
        f[10] = rng.nextBoolean() ? 1.0 : 0.0; // hour segment
        return f;
    }

    private double generateMockLabel(double[] feats, Random rng) {
        double score = feats[5] * 3.0 + feats[3] * 2.0 - feats[9] * 1.5 + 0.3;
        double prob = 1.0 / (1.0 + Math.exp(-score));
        return rng.nextDouble() < prob ? 1.0 : 0.0;
    }
}
