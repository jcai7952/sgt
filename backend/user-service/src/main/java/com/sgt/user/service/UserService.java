package com.sgt.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.User;
import com.sgt.common.mapper.UserMapper;
import com.sgt.user.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 用户服务
 *
 * 核心功能：
 * 1. 用户注册/登录
 * 2. 用户信息 CRUD
 * 3. 密码管理
 * 4. 用户状态管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder;

    /**
     * 用户注册
     */
    public Map<String, String> register(String username, String password,
                                         String email, String phone, String nickname) {
        // 检查用户名唯一
        if (userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username)) != null) {
            throw new RuntimeException("用户名已存在");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setEmail(email);
        user.setPhone(phone);
        user.setNickname(nickname != null ? nickname : username);
        user.setRole("USER");
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        Map<String, String> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("username", user.getUsername());
        result.put("userId", String.valueOf(user.getId()));

        log.info("用户注册成功: username={}", username);
        return result;
    }

    /**
     * 用户登录
     */
    public Map<String, String> login(String username, String password) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));

        if (user == null) throw new RuntimeException("用户不存在");
        if (user.getStatus() == 0) throw new RuntimeException("账号已被禁用");
        if (!encoder.matches(password, user.getPassword())) throw new RuntimeException("密码错误");

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        // 更新最后登录时间（entity 暂未定义 lastLoginTime 字段，跳过）
        // user.setLastLoginTime(LocalDateTime.now());
        // userMapper.updateById(user);

        Map<String, String> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("username", user.getUsername());
        result.put("role", user.getRole());
        result.put("avatar", user.getAvatar() != null ? user.getAvatar() : "");
        result.put("userId", String.valueOf(user.getId()));

        log.info("用户登录成功: username={}", username);
        return result;
    }

    /**
     * 获取用户信息
     */
    public User getUserById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user != null) user.setPassword(null); // 不返回密码
        return user;
    }

    /**
     * 获取用户信息（脱敏）
     */
    public User getUserProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return null;
        user.setPassword(null);
        return user;
    }

    /**
     * 更新用户信息
     */
    public User updateProfile(Long userId, User profile) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        if (profile.getNickname() != null) user.setNickname(profile.getNickname());
        if (profile.getEmail() != null) user.setEmail(profile.getEmail());
        if (profile.getPhone() != null) user.setPhone(profile.getPhone());
        if (profile.getAvatar() != null) user.setAvatar(profile.getAvatar());

        userMapper.updateById(user);
        user.setPassword(null);
        return user;
    }

    /**
     * 修改密码
     */
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        if (!encoder.matches(oldPassword, user.getPassword())) throw new RuntimeException("原密码错误");

        user.setPassword(encoder.encode(newPassword));
        userMapper.updateById(user);

        log.info("密码已修改: userId={}", userId);
    }

    /**
     * 重置密码（管理员或忘记密码）
     */
    public void resetPassword(Long userId, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        user.setPassword(encoder.encode(newPassword));
        userMapper.updateById(user);

        log.info("密码已重置: userId={}", userId);
    }

    /**
     * 禁用/启用用户
     */
    public void updateStatus(Long userId, int status) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        user.setStatus(status);
        userMapper.updateById(user);
        log.info("用户状态变更: userId={}, status={}", userId, status);
    }

    /**
     * 获取用户列表（管理后台）
     */
    public List<User> listUsers(int page, int pageSize) {
        var result = userMapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, pageSize),
                new LambdaQueryWrapper<User>().orderByDesc(User::getCreateTime));
        result.getRecords().forEach(u -> u.setPassword(null));
        return result.getRecords();
    }

    /**
     * 获取用户数量统计
     */
    public Map<String, Long> getUserStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("total", userMapper.selectCount(null));
        stats.put("active", userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getStatus, 1)));
        stats.put("disabled", userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getStatus, 0)));
        return stats;
    }
}
