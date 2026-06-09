package com.sgt.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.User;
import com.sgt.common.mapper.UserMapper;
import com.sgt.user.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 认证鉴权服务
 *
 * 核心功能：
 * 1. Token 签发/验证/刷新
 * 2. 登出（Token 黑名单）
 * 3. 会话管理
 * 4. 登录日志
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String TOKEN_BLACKLIST_KEY = "auth:blacklist:";
    private static final String SESSION_KEY = "auth:session:";
    private static final int TOKEN_EXPIRE_HOURS = 24;

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 签发 Token
     */
    public String issueToken(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        if (user.getStatus() == 0) throw new RuntimeException("账号已被禁用");

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());

        // 存入 Redis 会话
        String sessionKey = SESSION_KEY + userId;
        Map<String, Object> session = new LinkedHashMap<>();
        session.put("userId", userId);
        session.put("username", user.getUsername());
        session.put("role", user.getRole());
        session.put("token", token);
        session.put("loginTime", System.currentTimeMillis());
        redisTemplate.opsForHash().putAll(sessionKey, session);
        redisTemplate.expire(sessionKey, TOKEN_EXPIRE_HOURS, TimeUnit.HOURS);

        return token;
    }

    /**
     * 验证 Token
     */
    public boolean validateToken(String token) {
        try {
            // 检查黑名单
            String blackKey = TOKEN_BLACKLIST_KEY + token;
            if (Boolean.TRUE.equals(redisTemplate.hasKey(blackKey))) {
                return false;
            }

            return jwtUtil.validateToken(token);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从 Token 解析用户 ID
     */
    public Long getUserIdFromToken(String token) {
        try {
            return jwtUtil.getUserId(token);
        } catch (Exception e) {
            throw new RuntimeException("无效的 Token");
        }
    }

    /**
     * 刷新 Token
     */
    public String refreshToken(String oldToken) {
        Long userId = jwtUtil.getUserId(oldToken);
        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        // 旧 Token 加入黑名单
        addToBlacklist(oldToken);

        // 签发新 Token
        return issueToken(userId);
    }

    /**
     * 登出
     */
    public void logout(String token) {
        Long userId = jwtUtil.getUserId(token);

        // Token 加入黑名单
        addToBlacklist(token);

        // 清除 Redis 会话
        String sessionKey = SESSION_KEY + userId;
        redisTemplate.delete(sessionKey);

        log.info("用户登出: userId={}", userId);
    }

    /**
     * 强制踢出指定用户
     */
    public void forceLogout(Long userId) {
        // 清除会话
        String sessionKey = SESSION_KEY + userId;
        Map<Object, Object> session = redisTemplate.opsForHash().entries(sessionKey);
        if (session.containsKey("token")) {
            addToBlacklist(session.get("token").toString());
        }
        redisTemplate.delete(sessionKey);
        log.info("强制登出: userId={}", userId);
    }

    /**
     * 获取在线用户数
     */
    public long getOnlineCount() {
        Set<String> keys = redisTemplate.keys(SESSION_KEY + "*");
        return keys != null ? keys.size() : 0;
    }

    /**
     * 获取在线用户列表
     */
    public List<Map<String, Object>> getOnlineUsers() {
        Set<String> keys = redisTemplate.keys(SESSION_KEY + "*");
        if (keys == null || keys.isEmpty()) return Collections.emptyList();

        List<Map<String, Object>> users = new ArrayList<>();
        for (String key : keys) {
            Map<Object, Object> session = redisTemplate.opsForHash().entries(key);
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("userId", session.get("userId"));
            user.put("username", session.get("username"));
            user.put("role", session.get("role"));
            users.add(user);
        }
        return users;
    }

    // ========== 私有方法 ==========

    private void addToBlacklist(String token) {
        String key = TOKEN_BLACKLIST_KEY + token;
        redisTemplate.opsForValue().set(key, "1", jwtUtil.getExpiration(token).getTime() - System.currentTimeMillis(),
                TimeUnit.MILLISECONDS);
    }
}
