package com.sgt.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.User;
import com.sgt.common.entity.UserProfile;
import com.sgt.common.mapper.UserMapper;
import com.sgt.common.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 用户资料管理服务
 *
 * 核心功能：
 * 1. 用户档案 CRUD
 * 2. 收货地址管理
 * 3. 偏好设置
 * 4. 用户画像更新
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileManageService {

    private final UserMapper userMapper;
    private final UserProfileMapper profileMapper;

    // ========== 用户资料 ==========

    /**
     * 获取用户完整资料
     */
    public Map<String, Object> getFullProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        UserProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("email", user.getEmail());
        result.put("phone", user.getPhone());
        result.put("avatar", user.getAvatar());
        result.put("role", user.getRole());
        result.put("status", user.getStatus());
        result.put("createTime", user.getCreateTime());

        if (profile != null) {
            result.put("profile", profile);
            result.put("preferCategories", profile.getPreferCategories());
            result.put("lastActiveTime", profile.getLastActiveTime());
        }

        return result;
    }

    /**
     * 更新用户资料（昵称、邮箱、手机号等）
     */
    public User updateProfile(Long userId, Map<String, Object> updates) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        if (updates.containsKey("nickname")) user.setNickname((String) updates.get("nickname"));
        if (updates.containsKey("email")) user.setEmail((String) updates.get("email"));
        if (updates.containsKey("phone")) user.setPhone((String) updates.get("phone"));
        if (updates.containsKey("avatar")) user.setAvatar((String) updates.get("avatar"));

        userMapper.updateById(user);
        user.setPassword(null);
        log.info("用户资料更新: userId={}", userId);
        return user;
    }

    /**
     * 更新用户画像
     */
    public UserProfile updateProfile(Long userId, UserProfile update) {
        UserProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setPreferCategories(update.getPreferCategories());
            profile.setCategoryPreference(update.getCategoryPreference());
            profile.setBrandPreference(update.getBrandPreference());
            profile.setTagVector(update.getTagVector());
            profile.setLastActiveTime(LocalDateTime.now());
            profileMapper.insert(profile);
        } else {
            if (update.getPreferCategories() != null) profile.setPreferCategories(update.getPreferCategories());
            if (update.getTagVector() != null) profile.setTagVector(update.getTagVector());
            profile.setLastActiveTime(LocalDateTime.now());
            profileMapper.updateById(profile);
        }

        return profile;
    }

    // ========== 收货地址管理 ==========

    /**
     * 获取用户收货地址列表
     */
    public List<Map<String, Object>> getAddresses(Long userId) {
        // 简化实现：地址信息存储在 User 的扩展字段
        User user = userMapper.selectById(userId);
        if (user == null) return Collections.emptyList();

        // 模拟地址列表（真实场景应为单独的表）
        List<Map<String, Object>> addresses = new ArrayList<>();
        Map<String, Object> addr = new LinkedHashMap<>();
        addr.put("id", 1);
        addr.put("name", user.getNickname() != null ? user.getNickname() : user.getUsername());
        addr.put("phone", user.getPhone());
        addr.put("isDefault", true);
        addresses.add(addr);

        return addresses;
    }

    /**
     * 偏好设置
     */
    public Map<String, Object> getPreferences(Long userId) {
        UserProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        Map<String, Object> prefs = new LinkedHashMap<>();
        if (profile != null) {
            prefs.put("preferCategories", profile.getPreferCategories());
            prefs.put("tagVector", profile.getTagVector());
        }
        prefs.put("userId", userId);
        return prefs;
    }

    /**
     * 更新偏好设置
     */
    public void updatePreferences(Long userId, Map<String, Object> preferences) {
        UserProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<UserProfile>().eq(UserProfile::getUserId, userId));

        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setLastActiveTime(LocalDateTime.now());
        }

        if (preferences.containsKey("preferCategories")) {
            profile.setPreferCategories((String) preferences.get("preferCategories"));
        }
        if (preferences.containsKey("tagVector")) {
            profile.setTagVector((String) preferences.get("tagVector"));
        }

        if (profile.getId() == null) {
            profileMapper.insert(profile);
        } else {
            profileMapper.updateById(profile);
        }
    }
}
