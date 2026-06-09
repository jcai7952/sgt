package com.sgt.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sgt.common.entity.User;
import com.sgt.common.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 权限管理服务
 *
 * 核心功能：
 * 1. 角色管理（USER / ADMIN / SUPER_ADMIN）
 * 2. 权限校验
 * 3. 接口级权限控制
 * 4. 菜单级权限控制
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final UserMapper userMapper;

    /** 角色定义 */
    private static final String ROLE_USER = "USER";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";

    /** 预定义权限集 */
    private static final Map<String, List<String>> ROLE_PERMISSIONS = new LinkedHashMap<>();

    static {
        // 普通用户权限
        ROLE_PERMISSIONS.put(ROLE_USER, Arrays.asList(
                "product:view", "product:search",
                "order:create", "order:view", "order:cancel",
                "cart:add", "cart:view", "cart:delete",
                "user:profile:view", "user:profile:edit"
        ));

        // 管理员权限
        ROLE_PERMISSIONS.put(ROLE_ADMIN, Arrays.asList(
                "product:view", "product:search", "product:edit", "product:delete",
                "order:create", "order:view", "order:cancel", "order:manage",
                "cart:add", "cart:view", "cart:delete",
                "user:profile:view", "user:profile:edit",
                "admin:ad:manage", "admin:report:view", "admin:abtest:manage",
                "admin:dashboard:view", "admin:campaign:manage"
        ));

        // 超级管理员权限
        ROLE_PERMISSIONS.put(ROLE_SUPER_ADMIN, Collections.singletonList("*"));
    }

    /**
     * 检查用户是否有某权限
     */
    public boolean hasPermission(Long userId, String permission) {
        User user = userMapper.selectById(userId);
        if (user == null) return false;
        if (user.getStatus() == 0) return false; // 已禁用

        String role = user.getRole() != null ? user.getRole() : ROLE_USER;
        List<String> permissions = ROLE_PERMISSIONS.getOrDefault(role, Collections.emptyList());

        // SUPER_ADMIN 拥有所有权限
        if (permissions.contains("*")) return true;

        return permissions.contains(permission);
    }

    /**
     * 批量检查权限
     */
    public Map<String, Boolean> batchCheckPermission(Long userId, List<String> permissions) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String perm : permissions) {
            result.put(perm, hasPermission(userId, perm));
        }
        return result;
    }

    /**
     * 获取用户的所有权限
     */
    public List<String> getUserPermissions(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return Collections.emptyList();

        String role = user.getRole() != null ? user.getRole() : ROLE_USER;
        List<String> permissions = ROLE_PERMISSIONS.getOrDefault(role, Collections.emptyList());

        if (permissions.contains("*")) {
            // 返回所有权限
            return ROLE_PERMISSIONS.values().stream()
                    .flatMap(Collection::stream)
                    .filter(p -> !"*".equals(p))
                    .distinct()
                    .toList();
        }

        return new ArrayList<>(permissions);
    }

    /**
     * 更改用户角色
     */
    public void assignRole(Long userId, String role) {
        if (!ROLE_PERMISSIONS.containsKey(role)) {
            throw new RuntimeException("无效的角色: " + role);
        }

        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        user.setRole(role);
        userMapper.updateById(user);

        log.info("角色已分配: userId={}, role={}", userId, role);
    }

    /**
     * 获取所有角色定义
     */
    public List<Map<String, Object>> getRoleDefinitions() {
        List<Map<String, Object>> roles = new ArrayList<>();

        Map<String, Object> userRole = new LinkedHashMap<>();
        userRole.put("role", ROLE_USER);
        userRole.put("name", "普通用户");
        userRole.put("permissionCount", ROLE_PERMISSIONS.get(ROLE_USER).size());
        roles.add(userRole);

        Map<String, Object> adminRole = new LinkedHashMap<>();
        adminRole.put("role", ROLE_ADMIN);
        adminRole.put("name", "管理员");
        adminRole.put("permissionCount", ROLE_PERMISSIONS.get(ROLE_ADMIN).size());
        roles.add(adminRole);

        Map<String, Object> superRole = new LinkedHashMap<>();
        superRole.put("role", ROLE_SUPER_ADMIN);
        superRole.put("name", "超级管理员");
        superRole.put("permissionCount", 0); // 全部权限
        roles.add(superRole);

        return roles;
    }

    /**
     * 检查是否管理员
     */
    public boolean isAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && (ROLE_ADMIN.equals(user.getRole()) || ROLE_SUPER_ADMIN.equals(user.getRole()));
    }

    /**
     * 检查是否超级管理员
     */
    public boolean isSuperAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        return user != null && ROLE_SUPER_ADMIN.equals(user.getRole());
    }

    /**
     * 获取各角色用户数量统计
     */
    public Map<String, Long> getRoleStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        for (String role : ROLE_PERMISSIONS.keySet()) {
            Long count = userMapper.selectCount(
                    new LambdaQueryWrapper<User>().eq(User::getRole, role));
            stats.put(role, count != null ? count : 0);
        }
        return stats;
    }
}
