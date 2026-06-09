package com.sgt.recommend.model;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户-物品交互矩阵
 * 
 * 评分规则（隐式反馈转显式评分）:
 * - 曝光: 1 分
 * - 点击: 2 分
 * - 收藏: 3 分
 * - 加购: 4 分
 * - 购买: 5 分
 */
public class UserItemMatrix {

    /** userID -> (itemId -> rating) */
    private final Map<Long, Map<Long, Double>> userItemRatings = new ConcurrentHashMap<>();

    /** itemId -> (userId -> rating) */
    private final Map<Long, Map<Long, Double>> itemUserRatings = new ConcurrentHashMap<>();

    /**
     * 添加/更新评分
     */
    public void addRating(long userId, long itemId, double rating) {
        userItemRatings.computeIfAbsent(userId, k -> new ConcurrentHashMap<>()).put(itemId, rating);
        itemUserRatings.computeIfAbsent(itemId, k -> new ConcurrentHashMap<>()).put(userId, rating);
    }

    /**
     * 获取用户对所有物品的评分
     */
    public Map<Long, Double> getUserRatings(long userId) {
        return userItemRatings.getOrDefault(userId, Collections.emptyMap());
    }

    /**
     * 获取物品被所有用户的评分
     */
    public Map<Long, Double> getItemRatings(long itemId) {
        return itemUserRatings.getOrDefault(itemId, Collections.emptyMap());
    }

    /**
     * 获取所有用户 ID
     */
    public Set<Long> getAllUsers() {
        return userItemRatings.keySet();
    }

    /**
     * 获取所有物品 ID
     */
    public Set<Long> getAllItems() {
        return itemUserRatings.keySet();
    }

    public int userCount() {
        return userItemRatings.size();
    }

    public int itemCount() {
        return itemUserRatings.size();
    }
}
