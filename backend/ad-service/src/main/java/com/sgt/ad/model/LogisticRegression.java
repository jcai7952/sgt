package com.sgt.ad.model;

import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.Random;

/**
 * CTR 预估 - 逻辑回归模型
 * 
 * 公式: pCTR = sigmoid(w0 + w1*x1 + w2*x2 + ... + wn*xn)
 * sigmoid(x) = 1 / (1 + e^(-x))
 * 
 * 面试亮点：
 * 1. LR 是 CTR 预估经典 baseline
 * 2. 可解释性强（权重即特征重要性）
 * 3. 训练快、上线易
 */
@Slf4j
public class LogisticRegression {

    /** 权重向量 (含 bias w0) */
    private double[] weights;

    /** 学习率 */
    private double learningRate;

    /** L2 正则化系数 */
    private double lambda;

    public LogisticRegression(int featureDim, double learningRate, double lambda) {
        this.learningRate = learningRate;
        this.lambda = lambda;
        this.weights = new double[featureDim];
        // 小随机数初始化
        Random random = new Random(42);
        for (int i = 0; i < featureDim; i++) {
            weights[i] = random.nextGaussian() * 0.01;
        }
        weights[0] = -2.0; // bias 初始化为负值，默认低 CTR
    }

    /**
     * Sigmoid 函数
     */
    private double sigmoid(double x) {
        if (x >= 0) {
            return 1.0 / (1.0 + Math.exp(-x));
        }
        double expX = Math.exp(x);
        return expX / (1.0 + expX); // 数值稳定版本
    }

    /**
     * 预测 pCTR
     */
    public double predict(double[] features) {
        double z = dot(weights, features);
        return sigmoid(z);
    }

    /**
     * 批量预测
     */
    public double[] predictBatch(double[][] featuresBatch) {
        double[] results = new double[featuresBatch.length];
        for (int i = 0; i < featuresBatch.length; i++) {
            results[i] = predict(featuresBatch[i]);
        }
        return results;
    }

    /**
     * 随机梯度下降 (SGD) 训练
     * @param features 特征向量
     * @param label 真实标签 (0 或 1)
     */
    public void train(double[] features, double label) {
        double predicted = predict(features);
        double error = predicted - label;

        for (int i = 0; i < weights.length; i++) {
            double grad = error * features[i];
            // L2 正则化 (不对 bias 做正则化)
            if (i > 0) {
                grad += lambda * weights[i];
            }
            weights[i] -= learningRate * grad;
        }
    }

    /**
     * Mini-batch 训练
     */
    public void trainBatch(double[][] featuresBatch, double[] labels, int epochs) {
        log.info("开始训练 LR 模型，样本数: {}, 训练轮次: {}", labels.length, epochs);

        for (int epoch = 0; epoch < epochs; epoch++) {
            double totalLoss = 0.0;
            for (int i = 0; i < featuresBatch.length; i++) {
                double predicted = predict(featuresBatch[i]);
                totalLoss += logLoss(labels[i], predicted);
                train(featuresBatch[i], labels[i]);
            }
            if (epoch % 10 == 0) {
                log.info("Epoch {}: avg loss = {:.6f}", epoch, totalLoss / featuresBatch.length);
            }
        }
        log.info("LR 模型训练完成，权重: {}", Arrays.toString(weights));
    }

    /**
     * Log Loss (Binary Cross-Entropy)
     */
    private double logLoss(double yTrue, double yPred) {
        double eps = 1e-15;
        yPred = Math.max(eps, Math.min(1 - eps, yPred));
        return -yTrue * Math.log(yPred) - (1 - yTrue) * Math.log(1 - yPred);
    }

    /**
     * 向量点积
     */
    private double dot(double[] a, double[] b) {
        double result = 0.0;
        for (int i = 0; i < a.length; i++) {
            result += a[i] * b[i];
        }
        return result;
    }

    public double[] getWeights() {
        return weights;
    }
}
